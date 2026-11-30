# Relatório técnico: TurmalinaPB

Justificativas das decisões de mapeamento objeto-relacional (etapa 1, seções 1 a 8) e da API REST de expedições,
com a explicação do SQL da consulta Criteria (etapa 2, seções 9 e 10).
Pilha: Java 21, Spring Boot 3.5, Jakarta Persistence 3.1, Hibernate ORM 6.6 e PostgreSQL 17.

## 1. Entidades mapeadas

O modelo tem 14 entidades (o mínimo exigido é 8): Caverna, Setor, Pessoa, Pesquisador, GuiaEspeleologia,
Expedicao, PlanoSeguranca, AutorizacaoAmbiental, Participacao, Equipamento, MovimentacaoEquipamento,
Coleta, Amostra e RelatorioFinal. Há ainda dois tipos incorporáveis: Localizacao e Endereco. O diagrama
completo está em [diagrama-classes.md](diagrama-classes.md).

Nenhum conceito do enunciado foi omitido.

Estão implementados as 14 entidades, o `orm.xml` com as consultas dos seis casos do enunciado e os
indicadores em SQL nativo e o `pos-criacao.sql`. A etapa 2 acrescenta a entidade `Usuario`, usada só na
autenticação da API. A demonstração e o console de consultas da etapa 1 foram substituídos pela API e
continuam disponíveis na tag `etapa-1`.

## 2. Herança: `InheritanceType.JOINED`

| Critério | SINGLE_TABLE | TABLE_PER_CLASS | **JOINED** |
|---|---|---|---|
| NOT NULL nos atributos das subclasses | impossível (colunas de outros tipos ficam nulas) | possível | **possível** |
| FK para "qualquer pessoa" (Participacao, Movimentacao) | possível | **impossível** (não há tabela comum) | **possível** |
| FK só para pesquisador (Coleta) | impossível no banco | possível | **possível** |
| Novo tipo de pessoa | altera a tabela existente | nova tabela | **nova tabela, sem tocar nas existentes** |
| Consulta polimórfica | 1 tabela | UNION ALL | JOINs |

A integridade dos dados foi o que decidiu. O enunciado exige campos essenciais NOT NULL, e o pesquisador
e o guia têm atributos obrigatórios. Além disso, a coleta precisa referenciar especificamente um
**pesquisador**. Com JOINED, `coleta.pesquisador_id` é uma FK para `pesquisador(pessoa_id)`, e o banco
recusa um guia como responsável.

As consultas mais frequentes não precisam das especializações: a listagem de participantes projeta
apenas colunas de `pessoa`. Por isso o custo dos JOINs do JOINED só aparece quando o dado especializado
é realmente pedido. A coluna discriminadora `tipo_pessoa` é opcional em JOINED. Ela foi mantida para
deixar o tipo legível no banco e evitar que o Hibernate precise de `CASE` sobre as subtabelas.

## 3. Tipos incorporáveis

- **Localizacao** (latitude, longitude, datum), incorporada em `caverna`. Usa `numeric(9,6)`:
  6 casas decimais dão resolução de cerca de 0,11 m.
- **Endereco**, incorporado em `pessoa`.

As duas classes são imutáveis, com `equals/hashCode` por valor e sem `@Id`. Para mudar o valor,
substitui-se o objeto inteiro.

## 4. Associações: lado proprietário, cascata e orphanRemoval

| Associação | Cardinalidade | Proprietário (FK) | Cascata | orphanRemoval | Justificativa |
|---|---|---|---|---|---|
| Caverna → Setor | 1 : N bidirecional | Setor (`caverna_id`) | ALL | sim | O setor só existe dentro da caverna (composição). |
| Expedicao → Caverna | N : 1 unidirecional | Expedicao | — | — | A caverna tem vida própria. Não há coleção de expedições na caverna, porque ela só cresceria e nunca é navegada. |
| Expedicao ↔ Setor | N : N unidirecional | Expedicao (`expedicao_setor`) | — | — | O setor pertence à caverna; a expedição só o referencia. |
| Expedicao ↔ PlanoSeguranca | 1 : 1 bidirecional, obrigatória | **Expedicao** (`plano_seguranca_id` NOT NULL UNIQUE) | ALL | sim | Mesmo ciclo de vida. A FK fica na expedição para que o lado da expedição seja LAZY de verdade (ver §5). |
| Expedicao ↔ RelatorioFinal | 1 : 0..1 bidirecional | **Expedicao** (`relatorio_final_id` UNIQUE, anulável) | ALL | sim | Mesma razão; listar expedições não toca em `relatorio_final`. |
| Expedicao ↔ AutorizacaoAmbiental | 1 : N bidirecional | Autorizacao (`expedicao_id`) | ALL | sim | Guarda o histórico. "No máximo uma VIGENTE" é garantido por índice único parcial. |
| Expedicao ↔ Participacao ↔ Pessoa | entidade associativa | Participacao (2 FKs + UNIQUE) | ALL a partir da expedição | sim | Atributos próprios. `uk_participacao_expedicao_pessoa` impede duplicidade. |
| Expedicao ↔ Coleta | 1 : N bidirecional | Coleta | ALL | sim | A coleta é produto da expedição. |
| Coleta → Setor / Pesquisador | N : 1 | Coleta | — | — | Referências a entidades independentes. |
| Coleta ↔ Amostra | 1 : N bidirecional | Amostra | ALL | sim | Composição. |
| Movimentacao → Expedicao / Equipamento / Pessoa | N : 1 (×3) | Movimentacao | — | — | Registro operacional independente. Equipamento **não** tem coleção de movimentações: o histórico é obtido por consulta paginada. |

Não há cascata em direção a entidades com vida própria (Caverna, Setor a partir da expedição, Pessoa,
Equipamento). Se houvesse, remover uma expedição poderia apagar uma caverna ou uma pessoa.

Também não há cascata de Expedicao para MovimentacaoEquipamento. Enquanto houver movimentações, a FK
`fk_movimentacao_expedicao` impede a exclusão da expedição. Isso é intencional: o histórico patrimonial
dos equipamentos não deve sumir junto com a expedição.

Os métodos de domínio (`adicionarSetor`, `adicionarParticipante`, `registrarColeta`, `adicionarAmostra`,
`definirPlanoSeguranca`, ...) mantêm os dois lados das associações bidirecionais sincronizados. Eles
também verificam as regras do agregado: limite de participantes, pessoa duplicada, setor pertencente à
caverna, coleta apenas em setor abrangido e transições de situação. Nas trocas de plano e de relatório, o
novo objeto é validado antes de o antigo ser desvinculado, então uma troca rejeitada preserva as duas
associações; e a expedição não deixa de abranger um setor em que já registrou coleta.

## 5. Estratégia de carregamento

Regra geral: **todas as associações são LAZY**, inclusive `@ManyToOne` e `@OneToOne`, cujo padrão na
JPA é EAGER. O que cada caso de uso precisa é decidido na consulta (fetch join ou projeção), e não no
mapeamento.

- **@OneToOne e lado proprietário.** No lado *inverso* de um @OneToOne (`mappedBy`), o Hibernate precisa
  consultar a outra tabela para saber se o valor é nulo ou um proxy, então ali LAZY não é garantido.
  Por isso a FK do plano e a do relatório ficam em `expedicao`, e o lado da expedição, que é o navegado
  com frequência, é um proxy LAZY real.
- **Binários** (`mapaRota`, `arquivoPdf`, `fotografia`, `arquivo`) usam `@Lob @Basic(fetch = LAZY)` com
  bytecode enhancement (`hibernate-enhance-maven-plugin`). Sem o enhancement, LAZY em atributo básico é
  só uma dica. Mesmo assim, as consultas da aplicação não dependem disso: usam projeções que não
  selecionam as colunas binárias.
- **Coleções** (`setores`, `participacoes`, `coletas`, `amostras`, `autorizacoes`) são LAZY (padrão JPA).
- **Igualdade e proxies.** Quando a entidade sobrescreve `equals`, chamar `equals()` sobre um proxy LAZY
  faz o Hibernate inicializá-lo. `Hibernate.getClass()`/`getClassLazy()` também inicializam proxies de
  hierarquias. Assim, "a pessoa já participa?" viraria um N+1, com uma consulta por participante já
  cadastrado. Por isso:
  - `EntidadeBase.equals` compara o id e a raiz da hierarquia, lida do proxy sem inicializá-lo;
  - as regras de domínio comparam referências LAZY com `mesmaEntidade` (mesma instância ou mesmo id).

  Resultado: adicionar um participante custa 1 SQL, só para carregar as participações (medido em
  `ExpedicaoIT` com `Statistics.getPrepareStatementCount()`).

## 6. Consultas (enunciado, seção 9)

| # | Caso | Técnica | Comandos SQL |
|---|---|---|---|
| 1 | Listar expedições por período e situação | Projeção `select new ExpedicaoResumo(...)` com `join e.caverna` | 1 |
| 1b | *Anti-exemplo:* `select e from Expedicao e` + `getCaverna().getNomeOficial()` | — | 1 + N (uma por caverna distinta) |
| 2 | Detalhes da expedição com participantes e papéis, sem binários | `join fetch caverna` + `left join fetch setores`, e depois projeção `ParticipanteResumo` (sem endereço nem subtabelas) | 2 |
| 3 | Coletas com setor e pesquisador | `join fetch c.setor join fetch c.pesquisadorResponsavel` | 1 |
| 4 | Amostras apenas ao abrir a coleta | Consulta separada, projeção sem a fotografia | 1 |
| 5 | Equipamentos disponíveis numa faixa de datas | `NOT EXISTS` sobre movimentações, resolvido no banco com índice | 1 |
| 6 | Baixar mapa, autorização ou relatório | `select p.mapaRota ...` / `select a.arquivoPdf ...` / `select r.arquivo ...`: só a coluna do LOB | 1 cada |
| 7 | Indicadores (ranking de pesquisadores, resumo financeiro por caverna) | SQL nativo com `dense_rank() over` e `count(...) filter (where ...)`, mapeado para records por `constructor-result` | 1 cada |

Na etapa 1, a classe `app.Demonstracao` (tag `etapa-1`) executava cada caso e imprimia o número de comandos
SQL de cada um (`Statistics.getPrepareStatementCount()`). Na etapa 2, o perfil `demo` mostra no log o SQL de
cada requisição com os parâmetros. Os casos 1, 1b, 2 e 6 são conferidos em `ExpedicaoConsultasIT`, que
confirma que as projeções e os downloads não colocam nenhuma entidade no contexto de persistência.

### Consultas nomeadas externalizadas (`orm.xml`)

O texto de todas as consultas fica em `META-INF/orm.xml` (cabeçalho JPA 3.1). A aplicação o declara em
`spring.jpa.mapping-resources`, no `application.yml`, e os testes de persistência, com `<mapping-file>` no
`persistence.xml` de `src/test/resources`. São 12 `<named-query>` em JPQL e 2 `<named-native-query>`, o que
também atende ao pedido de registrar pelo menos duas consultas nomeadas em `orm.xml`. As classes de
`consulta/` só chamam `createNamedQuery("<Entidade>.<finalidade>", Tipo.class)`, e o `ExpedicaoRepository`
reaproveita duas delas na API.

Motivos:
- **Separação:** o texto da consulta fica fora do código, então é possível revisá-lo e ajustá-lo sem
  mexer na lógica Java.
- **Validação antecipada:** o Hibernate valida todas as consultas JPQL nomeadas ao criar o
  `EntityManagerFactory`. Um erro de sintaxe ou um atributo inexistente impede a aplicação de subir, em
  vez de falhar só quando a consulta é usada.
- **SQL nativo onde a JPQL não alcança:** função de janela (`dense_rank() over`) e agregação filtrada
  (`count(...) filter (where ...)`) do PostgreSQL. O resultado vai direto para records via
  `<sql-result-set-mapping>`/`<constructor-result>`.

Na etapa 1, o console `app.ConsoleConsultas` (tag `etapa-1`) listava e executava essas consultas; o roteiro
está em [consultas-ao-vivo.md](consultas-ao-vivo.md).

### Evidências

O SQL gerado em cada caso, com a contagem de comandos e o resultado, está em
[evidencias-sql.md](evidencias-sql.md). O contraste principal é entre o caso 1 (projeção: 1 comando) e
o anti-exemplo 1b (entidades com acesso LAZY à caverna: 1 + N comandos).

## 7. Tipos e restrições

- **Identificadores:** `GenerationType.IDENTITY`, que gera `bigint generated by default as identity`
  no PostgreSQL. Efeito colateral conhecido: o Hibernate não agrupa INSERTs em lote (JDBC batch).
- **Enumerações:** `EnumType.STRING`, com valor legível e estável se a ordem das constantes mudar. O
  Hibernate 6 também gera `CHECK (col in (...))`.
- **Booleanos:** `boolean` primitivo com `nullable = false`, persistido como `boolean` nativo do PostgreSQL.
- **Dinheiro:** `numeric(12,2)` para orçamento, custo e valor de aquisição; `numeric(10,2)` para diárias,
  bolsa e avaria.
- **Medições:** `numeric(14,6)` para massa/volume, `numeric(5,2)` para temperatura e umidade,
  `numeric(8,2)` para profundidade, e `numeric(9,6)` para coordenadas.
- **Datas:** `LocalDate` para datas sem horário (nascimento, emissão, validade, compra). `LocalDateTime`
  para data e hora locais de agenda ou campo (início e término previstos, coleta). `Instant` para
  instantes de eventos (retirada e devolução de equipamento), gravado como `timestamptz`, o que torna a
  verificação de sobreposição independente de fuso.
- **Binários:** `@Lob byte[]`. No PostgreSQL, o Hibernate 6 mapeia para `oid` (Large Object), sem Base64
  no domínio. Para não deixar objetos grandes (LOs) órfãos, o `pos-criacao.sql` instala a extensão `lo`
  e gatilhos `lo_manage`, que removem o LO quando a linha é apagada ou o arquivo é substituído. O script
  não apaga objetos grandes em massa: recriar o esquema apaga as tabelas sem disparar os gatilhos, e os LOs
  dessas linhas ficam órfãos. Eles são removidos com `vacuumlo`, ferramenta do PostgreSQL que só apaga os
  LOs que nenhuma coluna do banco referencia (por exemplo,
  `docker compose exec postgres vacuumlo -U turmalina turmalina`).
- **Unicidade:** CPF, e-mail, código ambiental da caverna, código da expedição, código patrimonial,
  código de campo da amostra, registro do pesquisador, credenciamento do guia, (caverna, denominação do
  setor), (órgão, número da autorização), (expedição, pessoa) na participação, e as FKs 1:1 da expedição.
- **CHECKs** (`@org.hibernate.annotations.Check`): término > início, valores não negativos, umidade entre
  0 e 100, validade ≥ emissão, devolução ≥ retirada, quantidade de amostra > 0, entre outros.
- **Restrição fora das anotações:** o índice único parcial `uk_autorizacao_vigente_por_expedicao`
  (`WHERE situacao = 'VIGENTE'`) não é expressável em JPA e fica no `pos-criacao.sql`, executado depois
  da criação das tabelas.

## 8. Decisões de domínio

Três pontos não são resolvidos só pelo enunciado. A equipe decidiu cada um e manteve o código coerente com a
decisão:

- **D01, equipamento aguardando calibração:** equipamentos `EM_MANUTENCAO`, `BAIXADO` ou
  `AGUARDANDO_CALIBRACAO` não aparecem como disponíveis (`Equipamento.listarDisponiveisNoPeriodo`). Um
  instrumento sem calibração compromete a medição científica e a segurança da equipe. Detalhes em
  [evidencias-sql.md](evidencias-sql.md).
- **D02, anexos obrigatórios:** o PDF assinado da autorização e o arquivo do relatório final são obrigatórios
  (`nullable = false` e exigidos no construtor), porque a autorização só vale com o documento assinado e o
  relatório final é o próprio arquivo. O mapa de rota e a fotografia da amostra são opcionais: o plano e a
  amostra são registrados antes de esses arquivos existirem, e uma amostra pode não ser fotografada em campo.
  Quando o arquivo não existe, o download devolve `Optional.empty`.
- **D03, registro da coleta:** `registrarColeta` exige que a coleta ocorra em um setor abrangido pela
  expedição, mas não exige que o pesquisador responsável esteja entre os participantes nem que a expedição
  esteja `EM_ANDAMENTO`. O enunciado pede apenas um pesquisador responsável (seção 7), que pode ser de fora da
  equipe de campo, e o registro não depende da situação da expedição, para que as coletas possam ser lançadas
  a partir dos registros de campo mesmo depois da conclusão. A regra que o enunciado impõe continua garantida:
  a coleta ocorre em setor abrangido, e a expedição não deixa de abranger um setor com coleta.

## 9. Consulta dinâmica com Criteria API (etapa 2, seção 5 do enunciado)

`GET /api/expedicoes` executa `ExpedicaoRepository.buscarComFiltros`. O método é declarado no fragmento
`ExpedicaoRepositoryCustom` e implementado em `ExpedicaoRepositoryImpl` com `EntityManager`, `CriteriaBuilder` e
`CriteriaQuery`. São sete parâmetros opcionais e combináveis: `situacao`, `inicioDe`, `inicioAte`, `cavernaId`,
`orcamentoMinimo`, `participanteId` e `participanteNome`. Os dois últimos atravessam uma associação com coleção.

### Como cada parte do código aparece no SQL

| Criteria | SQL | Motivo |
|---|---|---|
| `consulta.from(Expedicao.class)` | `from expedicao e1_0` | raiz da consulta; o Hibernate gera o apelido |
| `expedicao.fetch("caverna")` | `join caverna c1_0 on ...` e as colunas de `c1_0` no `select` | a listagem mostra o nome da caverna; sem o fetch seria um comando por caverna (N+1). O `fetch` usa inner join por padrão, adequado porque a associação é obrigatória |
| `cb.equal(expedicao.get("caverna").get("id"), id)` | `e1_0.caverna_id=?` | o id da associação é a própria chave estrangeira, sem outro join |
| `cb.lessThan(inicioPrevisto, inicioAte + 1 dia)` | `e1_0.inicio_previsto<?` | inclui o último dia inteiro, até o instante antes da meia-noite |
| `expedicao.join("participacoes")` | `join participacao p1_0 on e1_0.id=p1_0.expedicao_id` | só existe quando há filtro de participante |
| `participacao.get("pessoa").get("id")` | `p1_0.pessoa_id=?` | chave estrangeira, sem join com `pessoa` |
| `participacao.join("pessoa")` | `join pessoa p2_0 on ...` | só com filtro de nome. A herança JOINED não acrescenta as tabelas das especializações, porque `nome` está em `pessoa` |
| `cb.like(cb.lower(nome), padrao, '!')` | `lower(p2_0.nome) like ? escape '!'` | busca por trecho sem diferenciar maiúsculas; `%` e `_` digitados são tratados como texto |
| `distinct(true)` | `select distinct` | só com filtro de participante (ver "Duplicidades") |
| `orderBy(..., cb.asc(id))` | `order by ..., e1_0.id` | o id desempata valores iguais, para nenhum item mudar de página |
| `setFirstResult` e `setMaxResults` | `offset ? rows fetch first ? rows only` | paginação no banco |
| `cb.count` ou `cb.countDistinct` | `select count(...)` | total de itens, em comando separado |

Os predicados são criados um a um, só para os filtros informados, e combinados com `and`. O mesmo método monta os
predicados da consulta e os da contagem, então as duas sempre filtram igual. Todo valor vira parâmetro (`?`): nenhum
texto digitado entra no comando, o que afasta injeção de SQL.

### SQL produzido pelo Hibernate

Capturado no log da aplicação, no perfil `demo`, com a carga de seis expedições. As listas de colunas foram abreviadas
com `...`; os comentários mostram os valores dos parâmetros.

**Sem filtros:** `GET /api/expedicoes`, 6 resultados, 1 comando. Não há `where` nem join com participação.

```sql
select e1_0.id, e1_0.codigo, ..., c1_0.id, c1_0.nome_oficial, ...
from expedicao e1_0
join caverna c1_0 on c1_0.id=e1_0.caverna_id
order by e1_0.inicio_previsto, e1_0.id
offset ? rows fetch first ? rows only
-- 0, 20
```

**Filtros da própria expedição:**
`?situacao=PLANEJADA&inicioDe=2026-10-01&inicioAte=2026-11-30&cavernaId=1&orcamentoMinimo=10000`, 1 resultado,
1 comando. O único join continua sendo o da caverna, e `inicioAte` virou `< 2026-12-01`.

```sql
select e1_0.id, e1_0.codigo, ..., c1_0.id, c1_0.nome_oficial, ...
from expedicao e1_0
join caverna c1_0 on c1_0.id=e1_0.caverna_id
where e1_0.situacao=?
  and e1_0.inicio_previsto>=?
  and e1_0.inicio_previsto<?
  and e1_0.caverna_id=?
  and e1_0.orcamento_aprovado>=?
order by e1_0.inicio_previsto, e1_0.id
offset ? rows fetch first ? rows only
-- PLANEJADA, 2026-10-01T00:00, 2026-12-01T00:00, 1, 10000, 0, 20
```

**Participante por id:** `?participanteId=1`, 3 resultados, 1 comando. Entra o join com `participacao`, mas não com
`pessoa`.

```sql
select distinct e1_0.id, e1_0.codigo, ..., c1_0.id, c1_0.nome_oficial, ...
from expedicao e1_0
join caverna c1_0 on c1_0.id=e1_0.caverna_id
join participacao p1_0 on e1_0.id=p1_0.expedicao_id
where p1_0.pessoa_id=?
order by e1_0.inicio_previsto, e1_0.id
offset ? rows fetch first ? rows only
-- 1, 0, 20
```

**Participante por nome, com página cheia:** `?participanteNome=a&size=2&sort=orcamentoAprovado,desc`, 2 de 4
resultados, 2 comandos. O segundo é a contagem, que usa `count(distinct ...)` e dispensa o join com a caverna.

```sql
select distinct e1_0.id, e1_0.codigo, ..., c1_0.id, c1_0.nome_oficial, ...
from expedicao e1_0
join caverna c1_0 on c1_0.id=e1_0.caverna_id
join participacao p1_0 on e1_0.id=p1_0.expedicao_id
join pessoa p2_0 on p2_0.id=p1_0.pessoa_id
where lower(p2_0.nome) like ? escape '!'
order by e1_0.orcamento_aprovado desc, e1_0.id
offset ? rows fetch first ? rows only
-- %a%, 0, 2

select count(distinct e1_0.id)
from expedicao e1_0
join participacao p1_0 on e1_0.id=p1_0.expedicao_id
join pessoa p2_0 on p2_0.id=p1_0.pessoa_id
where lower(p2_0.nome) like ? escape '!'
-- %a%
```

A contagem só é executada quando a página não revela o total. Se a primeira página vem incompleta, o total é a
quantidade de itens que ela trouxe, e `PageableExecutionUtils` dispensa o segundo comando.

### Duplicidades

O join com `participacao` produz uma linha por participante encontrado. Com a carga de demonstração,
`participanteNome=a` encontra:

| Expedição | Participantes com "a" no nome | Linhas sem `distinct` | Linhas com `distinct` |
|---|---|---|---|
| EXP-2026-001 | Ana Beatriz Lima, Caio Nóbrega, Maria Eduarda Souto, Ravi Medeiros | 4 | 1 |
| EXP-2026-004 | Ana Beatriz Lima, Maria Eduarda Souto | 2 | 1 |
| EXP-2026-005 | Caio Nóbrega, Ravi Medeiros | 2 | 1 |
| EXP-2026-006 | Ana Beatriz Lima | 1 | 1 |
| **Total** | | **9** | **4** |

Eliminar as repetições em Java não resolveria: o `offset`/`fetch first` é aplicado no banco, então a primeira página
de 2 itens teria duas linhas da EXP-2026-001, e o total informado seria 9. Por isso o `distinct` fica no SQL e a
contagem usa `count(distinct ...)`. Sem filtro de participante não há join com coleção, e o `distinct` não é usado.

Duas consequências do `distinct`:

- O PostgreSQL exige que as colunas do `order by` de um `select distinct` estejam no `select`. A ordenação é limitada
  às propriedades da própria expedição, por uma lista fechada no serviço; fora dela a resposta é 400.
- A única associação com `fetch` é a caverna, que é de valor único. Um `fetch` de coleção com paginação faria o
  Hibernate trazer todas as linhas e paginar em memória.

Os casos acima são verificados em `ExpedicaoCriteriaIT`, que compara os resultados e inspeciona o SQL gerado.

## 10. API de expedições (etapa 2)

| Operação | Sucesso | Comandos SQL | Recusas |
|---|---|---|---|
| `POST /api/expedicoes` | 201 com `Location` | 7, com dois setores | 400, 404 (caverna ou setor), 409 (código repetido) |
| `GET /api/expedicoes` | 200 | 1, mais a contagem quando necessária | 400 (filtro ou ordenação inválidos) |
| `GET /api/expedicoes/{id}` | 200 | 3 | 404 |
| `PUT /api/expedicoes/{id}` | 200 | 10, trocando um setor | 400, 404, 409 (regra de estado) |
| `DELETE /api/expedicoes/{id}` | 204 | 10, sem participantes nem autorizações | 404, 409 (coletas ou movimentações) |

- **Camadas.** O controlador só trata HTTP; o serviço abre a transação, aplica as regras entre agregados e converte
  para DTO ainda dentro dela; o domínio guarda as regras da expedição. Com `open-in-view` desligado, um acesso LAZY
  fora do serviço falharia, então o detalhe é montado antes de a transação terminar.
- **Consulta por id em 3 comandos.** A expedição com caverna e setores e os participantes vêm das consultas nomeadas
  do `orm.xml` criadas na etapa 1, reaproveitadas pelo repositório; o terceiro comando é o plano de segurança. Nenhum
  arquivo binário é lido.
- **DTOs separados para criar e atualizar.** Código e caverna não mudam depois da criação, então não existem em
  `ExpedicaoAtualizacao`. `id` e `situacao` não existem em nenhuma entrada.
- **PUT em expedição encerrada.** `Expedicao.atualizarDados` recusa `CONCLUIDA` e `CANCELADA` antes de qualquer
  alteração, e o serviço o chama antes de mexer nos setores e no plano. O relatório final continua podendo ser anexado
  depois da conclusão.
- **Plano de segurança alterado no lugar.** Trocar o objeto acionaria `orphanRemoval` e apagaria o mapa de rota
  enviado por upload; `PlanoSeguranca.atualizarDados` muda os campos e preserva o arquivo.
- **`setorIds` obrigatório.** A lista enviada substitui a atual. Uma lista vazia é uma escolha explícita; a ausência do
  campo é erro, para que um esquecimento não esvazie a expedição.
- **Remoção.** A cascata apagaria as coletas em silêncio, e a chave estrangeira das movimentações daria um erro sem
  explicação. O serviço verifica as duas situações antes e responde 409 com o motivo. O que pertence ao agregado
  (plano, autorizações, participações e relatório) é removido junto.
- **Código repetido.** O serviço verifica antes de gravar, para dar uma mensagem clara, e a restrição de unicidade do
  banco garante a regra quando duas requisições chegam ao mesmo tempo.
