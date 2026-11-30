# TurmalinaPB Expedições Científicas Subterrâneas

Projeto da disciplina Programação para a Web 3 (IFPB, Bacharelado em Engenharia de Software). O projeto modela um sistema de expedições científicas em cavernas, em duas etapas:

- **Etapa 1:** mapeamento objeto-relacional do modelo para o PostgreSQL com Jakarta Persistence (tag `etapa-1`).
- **Etapa 2:** API REST com Spring Boot sobre esse modelo, com autenticação JWT. Os endpoints estão na seção [API REST](#api-rest).

Equipe: Victor Véras, Alan Borba e Ícaro Pontes.

## Entregáveis da etapa 1

| Entregável pedido no enunciado | Onde está |
|---|---|
| Diagrama de classes UML | [docs/diagrama-classes.md](docs/diagrama-classes.md) |
| Entidades, enumerações e tipos incorporáveis | `src/main/java/br/edu/ifpb/pweb3/turmalina/dominio/` |
| Unidade de persistência e dependências | `src/main/resources/application.yml` e `pom.xml` (o `persistence.xml` da etapa 1 ficou em `src/test/resources/META-INF/`, usado pelos testes com PostgreSQL) |
| Consultas JPA | `src/main/resources/META-INF/orm.xml` e `src/main/java/br/edu/ifpb/pweb3/turmalina/consulta/` |
| SQL gerado pelas consultas | [docs/evidencias-sql.md](docs/evidencias-sql.md) |
| Relatório técnico (herança, dono das associações, cascatas, orphanRemoval e carregamento) | [docs/relatorio-tecnico.md](docs/relatorio-tecnico.md) |

## Entregáveis da etapa 2

| Entregável pedido no enunciado | Onde está |
|---|---|
| Dois CRUDs, DTOs, validação e tratamento de erros | pacotes `controller`, `service`, `repository`, `dto`, `mapper` e `exception` em `src/main/java/br/edu/ifpb/pweb3/turmalina/` |
| Consulta com Criteria API | `repository/ExpedicaoRepositoryCustom.java` e `repository/ExpedicaoRepositoryImpl.java`; o SQL gerado é explicado na seção 9 do [relatório técnico](docs/relatorio-tecnico.md) |
| Segurança com JWT | pacote `security` e `@PreAuthorize` nos `DELETE`; o mecanismo é explicado no [relatório de segurança](docs/relatorio-seguranca.md) |
| Criação e carga inicial do banco | perfil `demo`: `application-demo.yml`, `META-INF/sql/pos-criacao.sql` e `app/DadosExemplo.java` |
| Coleção do Postman | pasta [postman/](postman/), com a coleção, o ambiente e o arquivo de mapa usado no envio ([Testar pelo Postman](#testar-pelo-postman)) |
| Documentação OpenAPI e Swagger UI | `config/OpenApiConfig.java` e as anotações nos controladores e DTOs ([Testar pelo Swagger](#testar-pelo-swagger)) |
| Configuração, credenciais, execução e Swagger | [Como executar](#como-executar) |

## Tecnologias

- Java 21
- Spring Boot 3.5 (Spring Web, Spring Data JPA, Bean Validation e Spring Security com JWT)
- Jakarta Persistence 3.1 com Hibernate ORM 6.6
- springdoc-openapi 2.8 e MapStruct 1.6
- PostgreSQL 17
- Maven 3.9.9, baixado automaticamente pelo Maven Wrapper
- JUnit 5
- Docker Compose e GitHub Actions

## Modelo

O modelo do domínio tem 14 entidades: `Caverna`, `Setor`, `Pessoa`, `Pesquisador`, `GuiaEspeleologia`, `Expedicao`, `PlanoSeguranca`, `AutorizacaoAmbiental`, `Participacao`, `Equipamento`, `MovimentacaoEquipamento`, `Coleta`, `Amostra` e `RelatorioFinal`. A etapa 2 acrescenta a entidade `Usuario`, usada na autenticação.

- **Herança:** `Pesquisador` e `GuiaEspeleologia` especializam `Pessoa` com a estratégia `JOINED`. Cada especialização tem tabela própria ligada à tabela `pessoa`, e a coluna `tipo_pessoa` identifica o tipo de cada registro.
- **Tipos incorporáveis:** `Localizacao` fica na tabela `caverna`, e `Endereco` fica na tabela `pessoa`. Nenhum dos dois tem identidade ou tabela própria.
- **Associações:** há relações 1:1 (expedição e plano de segurança, expedição e relatório final), 1:N (caverna e setores, expedição e coletas, coleta e amostras) e duas entidades associativas (`Participacao` e `MovimentacaoEquipamento`).
- **Tipos de dados:** as 18 enumerações são gravadas como texto, os campos lógicos são `boolean` do PostgreSQL, as datas usam `java.time`, os valores monetários e as medições usam `numeric` com precisão definida, e os arquivos são objetos grandes (`@Lob`).
- **Integridade:** os identificadores são gerados pelo banco (`IDENTITY`). As regras de obrigatoriedade, tamanho, unicidade e valores válidos estão nas anotações e são criadas como restrições no esquema. O script `META-INF/sql/pos-criacao.sql` cria as regras que o Hibernate não gera, como a de uma única autorização vigente por expedição.

As justificativas de cada decisão estão no [relatório técnico](docs/relatorio-tecnico.md).

## Consultas

### Os seis casos do enunciado

| Caso | Consulta nomeada | Método | Comandos SQL |
|---|---|---|---|
| Expedições por período e situação | `Expedicao.listarPorPeriodoESituacao` | `ExpedicaoConsultas.listarPorPeriodoESituacao` | 1 |
| Detalhes de uma expedição com participantes, sem arquivos | `Expedicao.buscarComCavernaESetores` e `Participacao.listarResumoPorExpedicao` | `ExpedicaoConsultas.carregarDetalhes` | 2 |
| Coletas de uma expedição com setor e pesquisador | `Coleta.listarPorExpedicaoComSetorEPesquisador` | `ColetaConsultas.listarPorExpedicao` | 1 |
| Amostras de uma coleta, ao abrir os detalhes | `Amostra.listarResumoPorColeta` | `ColetaConsultas.listarAmostras` | 1 |
| Equipamentos disponíveis num período, sem carregar o histórico | `Equipamento.listarDisponiveisNoPeriodo` | `EquipamentoConsultas.listarDisponiveis` | 1 |
| Download separado do mapa, da autorização ou do relatório | `PlanoSeguranca.mapaRotaPorExpedicao`, `AutorizacaoAmbiental.pdfPorExpedicaoESituacao` e `RelatorioFinal.arquivoPorExpedicao` | `ArquivoConsultas` | 1 por arquivo |

As listagens usam projeções e `join fetch` para buscar apenas o necessário, e os arquivos só são lidos pelas consultas de download. O SQL gerado em cada caso e a contagem de comandos estão em [docs/evidencias-sql.md](docs/evidencias-sql.md). O mesmo documento mostra, para comparação, uma listagem feita do jeito errado, que provoca o problema N+1.

### Consultas nomeadas no `orm.xml`

As consultas do sistema, executadas pelas classes do pacote `consulta`, estão registradas em `src/main/resources/META-INF/orm.xml`, com o cabeçalho da JPA 3.1, e nenhuma está em anotações nas entidades. São 14 consultas nomeadas: 12 em JPQL e 2 em SQL nativo. As nativas usam recursos do PostgreSQL que a JPQL não oferece: um ranking de pesquisadores com `dense_rank()` e um resumo financeiro por caverna com `count(...) filter (where ...)`. A aplicação declara o arquivo em `spring.jpa.mapping-resources`, e o `persistence.xml` usado pelos testes o declara com `<mapping-file>`.

## API REST

| Operação | Método e URI | Sucesso | Perfis |
|---|---|---|---|
| Login | `POST /api/auth/login` | 200 | público |
| Criar caverna | `POST /api/cavernas` | 201 com `Location` | PESQUISADOR, ADMINISTRADOR |
| Listar cavernas | `GET /api/cavernas` | 200, paginado | qualquer perfil |
| Consultar caverna | `GET /api/cavernas/{id}` | 200 | qualquer perfil |
| Atualizar caverna | `PUT /api/cavernas/{id}` | 200 | PESQUISADOR, ADMINISTRADOR |
| Remover caverna | `DELETE /api/cavernas/{id}` | 204 | PESQUISADOR, ADMINISTRADOR |
| Criar expedição | `POST /api/expedicoes` | 201 com `Location` | PESQUISADOR, ADMINISTRADOR |
| Listar expedições | `GET /api/expedicoes` | 200, paginado, com filtros | qualquer perfil |
| Consultar expedição | `GET /api/expedicoes/{id}` | 200 | qualquer perfil |
| Atualizar expedição | `PUT /api/expedicoes/{id}` | 200 | PESQUISADOR, ADMINISTRADOR |
| Remover expedição | `DELETE /api/expedicoes/{id}` | 204 | PESQUISADOR, ADMINISTRADOR |
| Enviar mapa de rota | `PUT /api/expedicoes/{id}/plano-seguranca/mapa` | 204 | PESQUISADOR, ADMINISTRADOR |
| Baixar mapa de rota | `GET /api/expedicoes/{id}/plano-seguranca/mapa` | 200 | qualquer perfil |

- **Autenticação:** exceto o login, o Swagger e a especificação OpenAPI, toda rota exige o cabeçalho `Authorization: Bearer <token>`. As senhas são gravadas com BCrypt.
- **Paginação:** as listagens aceitam `page`, `size` (padrão 20) e `sort`, por exemplo `?page=0&size=10&sort=municipio,desc`. Sem `sort`, as expedições vêm por `inicioPrevisto`.
- **Expedições:** o código e a caverna são definidos na criação e não mudam no `PUT`, e `setorIds` substitui a lista de setores. Expedição concluída ou cancelada não pode ser alterada, e expedição com coletas ou movimentações de equipamento não pode ser removida.
- **Mapa de rota:** enviado como `multipart/form-data` no campo `arquivo`. Aceita PNG, JPEG ou PDF de até 5 MB, conferidos pelo conteúdo. Expedição concluída ou cancelada não aceita troca do mapa.

### Filtros de expedições

`GET /api/expedicoes` aceita filtros opcionais, que podem ser combinados. A consulta é montada com Criteria API, e só o filtro informado entra no `where`.

| Parâmetro | Filtra por | Exemplo |
|---|---|---|
| `situacao` | `PLANEJADA`, `AUTORIZADA`, `EM_ANDAMENTO`, `CONCLUIDA` ou `CANCELADA` | `situacao=AUTORIZADA` |
| `inicioDe` e `inicioAte` | início previsto no período, incluindo os dois dias | `inicioDe=2026-11-01&inicioAte=2026-12-31` |
| `cavernaId` | caverna da expedição | `cavernaId=2` |
| `orcamentoMinimo` | orçamento aprovado maior ou igual ao valor | `orcamentoMinimo=18000.00` |
| `participanteId` | pessoa que participa da expedição | `participanteId=1` |
| `participanteNome` | trecho do nome de participante, sem diferenciar maiúsculas | `participanteNome=ana` |

### Erros

Os erros têm sempre o mesmo formato:

```json
{
  "instante": "2026-12-02T14:05:31Z",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Há campos inválidos na requisição.",
  "caminho": "/api/cavernas",
  "campos": [
    { "campo": "nomeOficial", "mensagem": "não deve estar em branco" }
  ]
}
```

| Status | Quando |
|---|---|
| 400 | dados, parâmetro, JSON ou arquivo inválido |
| 401 | token ausente, inválido ou expirado; credenciais erradas no login |
| 403 | perfil sem permissão |
| 404 | recurso ou caminho inexistente |
| 409 | código repetido, registro em uso, regra de estado ou alteração simultânea do mesmo registro |
| 413 | arquivo acima de 5 MB |
| 415 | tipo de conteúdo não suportado |
| 500 | erro inesperado, sem detalhes internos |

## Como executar

É preciso ter o JDK 21 e o Docker Desktop. O Maven não precisa ser instalado. Os comandos abaixo são executados na raiz do repositório. No PowerShell, use `.\mvnw.cmd` no lugar de `./mvnw`; para os acentos aparecerem corretamente no terminal do Windows, execute `chcp 65001` antes.

### Testes

```bash
./mvnw -B verify
```

Executa os testes que não usam banco de dados. Para incluir os testes com PostgreSQL:

```bash
docker compose --profile test up -d --wait postgres-test
./mvnw -B -Pintegracao verify
```

São 238 testes: 122 sem banco e 116 com PostgreSQL. Os testes de persistência criam um esquema próprio por classe e o removem ao final; os testes da API (`SegurancaIT`, `MapaRotaIT`, `CavernaApiIT` e `ExpedicaoFiltroIT`) usam o esquema `public` do banco de testes e apagam os registros que criam. O GitHub Actions executa os mesmos testes a cada push e pull request.

### Executar a aplicação

Antes de subir a aplicação pela primeira vez, copie `.env.example` para `.env` na raiz do projeto (no PowerShell, use `Copy-Item .env.example .env`). Sem o `.env`, a execução local falha por falta de `TURMALINA_JWT_SECRET`.

```bash
cp .env.example .env
```

```bash
docker compose up -d --wait postgres
./mvnw spring-boot:run
```

Sobe a aplicação em `http://localhost:8080`, ligada ao banco de desenvolvimento. Sem apagar dados, as tabelas são criadas ou atualizadas conforme o modelo. Para usar outra porta: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`. O mesmo pode ser feito dentro de um contêiner com `docker compose --profile app up --build app` (porta definida por `TURMALINA_APP_PORT`).

O perfil `demo` recria o esquema, aplica o script pós-criação e mostra no log o SQL gerado com os parâmetros. **Ele apaga os dados do banco configurado** e grava a carga de demonstração: usuários, cavernas e expedições nas cinco situações.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

A demonstração e o console de consultas da etapa 1 continuam disponíveis na tag `etapa-1`.

### Credenciais de demonstração

A carga do perfil `demo` (`DadosExemplo`) cria três usuários, com as senhas gravadas em BCrypt:

| Login | Senha | Perfil | Permissões |
|---|---|---|---|
| `admin` | `admin123` | `ADMINISTRADOR` | leitura, escrita e remoção |
| `pesquisador` | `pesquisador123` | `PESQUISADOR` | leitura, escrita e remoção |
| `consulta` | `consulta123` | `CONSULTA` | somente leitura (`GET`) |

Sem a carga, a tabela `usuario` fica vazia e não há como entrar: suba com o perfil `demo` ao menos uma vez. Depois disso, o perfil padrão e o contêiner `app` usam os mesmos usuários, porque os dados ficam no volume do banco de desenvolvimento.

### Testar pelo Swagger

1. Abra `http://localhost:8080/swagger-ui.html`.
2. Execute `POST /api/auth/login` com o login e a senha e copie o valor de `token` da resposta.
3. Clique em **Authorize** e cole só o token, sem o prefixo `Bearer`.
4. Execute as demais operações. O token vale 1 hora por padrão.

A especificação OpenAPI fica em `/v3/api-docs`.

### Testar pelo Postman

A pasta `postman/` tem a coleção `TurmalinaPB.postman_collection.json`, o ambiente `TurmalinaPB.postman_environment.json` e o arquivo `arquivos/mapa-teste.png`, enviado na requisição do mapa de rota. A coleção cobre login dos três perfis, os CRUDs de cavernas e expedições, o mapa de rota, a consulta Criteria sem filtros e com combinações diferentes, e os erros 400, 401, 403, 404 e 409. Cada requisição confere o status da resposta, e o token de cada perfil é guardado depois do login.

A coleção usa os registros da carga de demonstração, então a aplicação deve estar no perfil `demo`. Ela pode ser executada mais de uma vez seguida: o que ela cria, ela mesma remove.

1. No Postman, importe a coleção e o ambiente e selecione o ambiente **TurmalinaPB - Local (demo)**. A variável `baseUrl` aponta para `http://localhost:8080`.
2. Para o envio do mapa achar o arquivo, defina a raiz do repositório como *Working directory* nas configurações do Postman ou selecione de novo `postman/arquivos/mapa-teste.png` na requisição.
3. Execute a coleção inteira, na ordem, pelo *Collection Runner*.

Pelo terminal, na raiz do repositório e com Node.js instalado:

```bash
npx newman run postman/TurmalinaPB.postman_collection.json -e postman/TurmalinaPB.postman_environment.json
```

### Bancos e configuração

| Banco | Endereço | Uso |
|---|---|---|
| Desenvolvimento | `localhost:5434`, base `turmalina` | aplicação e perfil `demo`; os dados ficam no volume `dados-postgres` |
| Testes | `localhost:5435`, base `turmalina_test` | testes com PostgreSQL; os dados ficam só na memória do contêiner |

As variáveis abaixo podem ser definidas no ambiente ou no `.env`, que é lido pelo Docker Compose e pela execução local:

| Variável | Padrão | Uso |
|---|---|---|
| `TURMALINA_JWT_SECRET` | nenhum na execução local; valor de desenvolvimento no contêiner `app` | chave HMAC-SHA256 que assina os tokens, com pelo menos 32 bytes |
| `TURMALINA_JWT_EXPIRACAO` | `3600` | validade do token, em segundos |
| `TURMALINA_DB_USER` e `TURMALINA_DB_PASSWORD` | `turmalina` | credenciais do banco |
| `TURMALINA_DB_URL` | `jdbc:postgresql://localhost:5434/turmalina` | conexão da execução local |
| `TURMALINA_DB_PORT` e `TURMALINA_DB_NAME` | `5434` e `turmalina` | porta e nome do banco no Docker Compose; se mudarem, ajuste também `TURMALINA_DB_URL` |
| `TURMALINA_APP_PORT` | `8080` | porta do contêiner `app` |

Para desligar os bancos, use `docker compose --profile test down`.

## Estrutura do repositório

```
src/main/java/br/edu/ifpb/pweb3/turmalina/
├── TurmalinaApplication.java  classe principal do Spring Boot
├── dominio/            entidades e a classe base EntidadeBase
│   ├── enums/          enumerações
│   └── valor/          tipos incorporáveis (Localizacao e Endereco)
├── consulta/           classes que executam as consultas nomeadas
│   └── dto/            projeções usadas nas listagens
├── controller/ service/ repository/ dto/ mapper/ exception/ security/ config/
│                       camadas da API REST
└── app/                dados de exemplo e carga do perfil demo
src/main/resources/
├── application.yml     conexão e configuração do JPA
├── application-demo.yml perfil demo
└── META-INF/
    ├── orm.xml         consultas nomeadas
    └── sql/pos-criacao.sql regras criadas depois do esquema
src/test/java/          testes sem banco (*Test) e com PostgreSQL (*IT)
src/test/resources/META-INF/persistence.xml  unidade turmalinaPU usada pelos *IT
consultas/              consultas em arquivo (console da etapa 1)
postman/                coleção, ambiente e arquivo de mapa para o Postman
docs/                   diagramas, relatório, evidências e roteiros
```

## Documentação

- [Diagrama de classes](docs/diagrama-classes.md): entidades, tipos incorporáveis, associações, cardinalidades, enumerações e unicidades.
- [Relatório técnico](docs/relatorio-tecnico.md): justificativas do mapeamento e decisões de domínio; na etapa 2, o SQL da consulta Criteria e as decisões da API de expedições.
- [Relatório de segurança](docs/relatorio-seguranca.md): autenticação com JWT, senhas com BCrypt, permissões por perfil e respostas 401 e 403.
- [Evidências SQL](docs/evidencias-sql.md): SQL gerado e quantidade de comandos de cada caso do enunciado.
- [Consultas ao vivo](docs/consultas-ao-vivo.md): roteiro de consultas para a apresentação.
- [Diagrama inicial dos cadastros](docs/diagrama-cadastros.md): primeiro recorte do modelo, feito antes da implementação.
- Verificações de cada parte: [Victor](docs/validacao-victor.md) e [Alan](docs/validacao-alan.md), com os testes executados e as falhas encontradas e corrigidas.

## Divisão do trabalho

### Etapa 1

| Integrante | Parte | Principais itens |
|---|---|---|
| Victor Véras | Cadastros e infraestrutura | `EntidadeBase`, cavernas, setores, pessoas e herança, tipos incorporáveis, unidade de persistência, Docker, testes com PostgreSQL, integração contínua, console de consultas e diagrama de classes |
| Alan Borba | Planejamento | expedição, plano de segurança, autorização ambiental, participação, `orm.xml`, consultas de expedição e de download, script pós-criação e relatório técnico |
| Ícaro Pontes | Operação e resultados | equipamentos e movimentações, coletas, amostras, relatório final, consultas de coletas e equipamentos, indicadores, dados de exemplo, demonstração e evidências SQL |

### Etapa 2

| Integrante | Parte | Principais itens |
|---|---|---|
| Victor Véras | Cavernas e infraestrutura | migração para Spring Boot, CRUD de cavernas, tratamento de erros, mapa de rota, configuração do OpenAPI e README |
| Alan Borba | Expedições | CRUD de expedições, regras do `PUT` e do `DELETE`, consulta dinâmica com Criteria API, documentação OpenAPI das expedições e explicação do SQL no relatório técnico |
| Ícaro Pontes | Segurança e dados | autenticação JWT, usuários e perfis, carga de demonstração, coleção do Postman e relatório de segurança |
