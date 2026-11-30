# Relatório de Segurança — TurmalinaPB (Etapa 2)

Este documento descreve a arquitetura de autenticação e autorização implementada na API REST do **TurmalinaPB**, as regras de controle de acesso por perfil e as evidências de validação automatizada e manual.

---

## 1. Arquitetura de Autenticação e Sessão

A segurança da aplicação é implementada com **Spring Security 6** (`@EnableWebSecurity` e `@EnableMethodSecurity` em `SecurityConfig`), operando em modo totalmente **stateless** (`SessionCreationPolicy.STATELESS`), sem armazenamento de sessão HTTP no servidor e com proteção CSRF desabilitada (`AbstractHttpConfigurer::disable`), adequada para APIs REST baseadas em tokens.

### 1.1. Armazenamento de Senhas (`BCrypt`)
- As credenciais dos usuários são persistidas na entidade `Usuario` (`login` normalizado em minúsculas com `Locale.ROOT` e `senhaHash`).
- O bean `PasswordEncoder` (`JwtConfig`) utiliza **`BCryptPasswordEncoder`**, garantindo hashing com salt aleatório por senha e impedindo o armazenamento de senhas em texto puro.
- O carregamento das credenciais durante a autenticação é realizado por `UsuarioDetailsService` em transação somente leitura (`@Transactional(readOnly = true)`), atribuindo a autoridade correspondente ao `Perfil` (`ROLE_ADMINISTRADOR`, `ROLE_PESQUISADOR` ou `ROLE_CONSULTA`).

### 1.2. Emissão e Validação de Tokens JWT (`HS256`)
- **Endpoint de emissão:** `POST /api/auth/login` (`AuthController`), anotado com `@SecurityRequirements` na documentação OpenAPI por ser público.
- **Assinatura criptográfica (`JwtConfig` e `TokenService`):**
  - Algoritmo simétrico **HMAC-SHA256 (`HS256`)** via `NimbusJwtEncoder` e `NimbusJwtDecoder`.
  - Chave secreta configurada pela variável de ambiente `TURMALINA_JWT_SECRET`, com validação explícita na inicialização exigindo **no mínimo 32 bytes (256 bits)** (`IllegalStateException` caso o tamanho mínimo não seja atendido).
- **Claims emitidas (`TokenService`):**
  - `iss` (`issuer`): `"turmalina-pb"`
  - `sub` (`subject`): login do usuário autenticado
  - `iat` (`issuedAt`): instante de emissão
  - `exp` (`expiresAt`): instante de expiração configurado por `turmalina.jwt.expiracao-segundos` (padrão: **3600 segundos / 1 hora**)
  - `roles`: lista com o nome do perfil do usuário (ex.: `["ADMINISTRADOR"]`), convertida pelo `JwtAuthenticationConverter` com prefixo `"ROLE_"`.

---

## 2. Matriz de Autorização e Controle de Acesso

As regras de autorização combinam restrições declarativas por rota e método HTTP em `SecurityConfig` com verificações em nível de método via `@PreAuthorize`:

| Recurso / Rota | Métodos HTTP | Perfis Autorizados | Mecanismo de Proteção |
| :--- | :--- | :--- | :--- |
| `/api/auth/login` | `POST` | Público (`permitAll`) | `SecurityConfig` |
| `/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**` | `GET` | Público (`permitAll`) | `SecurityConfig` |
| `/api/cavernas/**` | `GET` | `CONSULTA`, `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` (`hasAnyRole`) |
| `/api/cavernas/**` | `POST`, `PUT` | `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` (`hasAnyRole`) |
| `/api/cavernas/{id}` | `DELETE` | `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` + `@PreAuthorize` |
| `/api/expedicoes/**` | `GET` | `CONSULTA`, `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` (`hasAnyRole`) |
| `/api/expedicoes/**` | `POST`, `PUT` | `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` (`hasAnyRole`) |
| `/api/expedicoes/{id}` | `DELETE` | `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` + `@PreAuthorize` |
| `/api/expedicoes/{expedicaoId}/plano-seguranca/mapa` | `GET` | `CONSULTA`, `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` (`GET /api/expedicoes/**`) |
| `/api/expedicoes/{expedicaoId}/plano-seguranca/mapa` | `PUT` | `PESQUISADOR`, `ADMINISTRADOR` | `SecurityConfig` (`PUT /api/expedicoes/**`) |
| Qualquer outra rota (`anyRequest`) | Todos | Usuário autenticado (`authenticated`) | `SecurityConfig` |

---

## 3. Tratamento Padronizado de Falhas de Segurança e Upload

As respostas de erro de autenticação e autorização seguem o contrato único `ErroResposta` (JSON em UTF-8 com `instante`, `status`, `erro`, `mensagem`, `caminho` e `campos`), evitando vazamento de stack traces ou detalhes internos:

- **`401 Unauthorized` (`AutenticacaoEntryPoint` e `TratadorGlobalDeErros`):** acionado pelo `AutenticacaoEntryPoint` quando o cabeçalho `Authorization: Bearer <token>` está ausente, malformado, expirado ou com assinatura inválida; tentativas de login com credenciais inválidas em `POST /api/auth/login` são tratadas e respondidas pelo `TratadorGlobalDeErros`.
- **`403 Forbidden` (`AcessoNegadoHandler`):** acionado quando um token válido é apresentado, mas o perfil associado (por exemplo, `CONSULTA`) não possui permissão para executar operações de escrita (`POST`, `PUT`) ou exclusão (`DELETE`).
- **Validação de integridade de arquivos (`MapaRotaController` / `MapaRotaService`):** além da restrição de perfil no upload (`PUT /api/expedicoes/{id}/plano-seguranca/mapa`), o conteúdo binário do arquivo enviado via `multipart/form-data` é inspecionado (magic bytes) para aceitar apenas PNG, JPEG ou PDF de até 5 MB, retornando `400 Bad Request` para arquivo vazio ou de tipo inválido e `413 Payload Too Large` quando o limite de tamanho é excedido.

---

## 4. Evidências de Verificação

### 4.1. Testes Automatizados de Integração
A suíte de testes de integração (`mvnw.cmd -B -Pintegracao verify`) valida os controles de segurança contra banco PostgreSQL real:
- **`SegurancaIT`:** verifica login com credenciais válidas e inválidas (`401`), rejeição de requisições sem token (`401`), acesso de leitura permitido ao perfil `CONSULTA` (`200`), bloqueio de criação/atualização/remoção para `CONSULTA` (`403`) e liberação de operações de escrita para `PESQUISADOR` e `ADMINISTRADOR` (não cobre cenários de token adulterado ou expirado).
- **`CavernaApiIT`:** cobre exclusivamente cenários de remoção simultânea (`409 Conflict`) e paginação/limite de página (`GET /api/cavernas`), não abrangendo todo o CRUD nem autenticação/autorização.
- **`MapaRotaIT`:** valida upload e download de mapas de rota e as respostas de erro (`400`, `403`, `404`), sendo que o cenário de tamanho excedido (`413 Payload Too Large`) não possui teste automatizado na suíte.

### 4.2. Validação Manual via Postman e Swagger UI
- **Coleção Postman (`postman/TurmalinaPB.postman_collection.json` e `postman/TurmalinaPB.postman_environment.json`):** contempla os fluxos de autenticação para os três perfis de demonstração (`admin`, `pesquisador`, `consulta`), captura automática dos tokens JWT, operações de leitura, criação, atualização, filtragem e remoção em Cavernas, Mapa de Rota e Expedições, além de casos negativos (`400`, `401`, `403`, `404` e `409`).
- **Swagger UI (`/swagger-ui.html`):** configurado com esquema `bearerAuth` (`JWT`) e rota `/api/auth/login` marcada como pública (`@SecurityRequirements`).