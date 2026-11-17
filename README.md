# OrangeSentinel Auth

Serviço de **autenticação** do OrangeSentinel (banco digital simulado com motor antifraude em grafos para detectar
contas laranja). É dono dos usuários e emite os tokens JWT que os demais serviços validam.

| Serviço | Responsabilidade | Repositório |
|---|---|---|
| **auth** (este) | Usuários, login, registro, emissão do JWT, chaves públicas (JWKS) | `oranges-sentinel-auth` |
| banco | Contas, chaves Pix, transações, extrato | `oranges-sentinel` |
| motor | Grafo, score de risco, alertas, parâmetros, simulador | `oranges-sentinel-motor` |
| frontend | Interface Vue.js | `oranges-sentinel-frontend` |

## Como funciona a segurança

- O token é um JWT assinado com **RS256**. Só o auth tem a chave privada.
- Banco e motor validam o token buscando a chave pública em `GET /.well-known/jwks.json` (configure o
  `issuer-uri`/`jwk-set-uri` neles). Nenhum deles consegue forjar um token.
- As claims são `sub` (id do usuário), `nome`, `cpf`, `roles` (`CLIENTE`, `ANALISTA` ou `ADMIN`), `iss` e `exp`. Nome e CPF
  vão no token porque o banco guarda uma cópia deles ao abrir a conta (chave Pix do tipo CPF).
- Chamadas **entre serviços** usam `/internal/**`, protegido pelo header `X-Internal-Key` (chave compartilhada em
  `INTERNAL_KEY`). Sem a variável, a API interna fica fechada.

## Endpoints

| Método | Rota | Perfil |
|---|---|---|
| POST | `/api/auth/registro`, `/api/auth/login` | público |
| GET | `/.well-known/jwks.json` | público |
| GET/PUT | `/api/usuarios/me` | autenticado |
| GET/POST/PATCH | `/api/admin/usuarios` | admin |
| GET | `/internal/usuarios?ids=1,2` | interno (`X-Internal-Key`) |
| POST/DELETE | `/internal/usuarios/simulados` | interno (usado pelo simulador do motor) |

O registro cria um `CLIENTE` e chama `POST {BANCO_URL}/internal/contas/inicial` (`{"usuarioId", "titular", "cpf"}`) para abrir
a conta corrente. Se o banco estiver fora do ar o cadastro não falha: a conta pode ser aberta depois em
`POST /api/contas`.

## Rodando localmente

```bash
# PostgreSQL compartilhado: suba com `docker compose up -d` no repositório do banco (localhost:5432)
./mvnw spring-boot:run   # perfil dev, Swagger em :8081/swagger-ui.html
./mvnw test              # integração pula sozinha sem Docker
```

Em dev, sem `JWT_PRIVATE_KEY`, o serviço gera um par de chaves efêmero a cada inicialização (os tokens deixam de
valer ao reiniciar). Em produção a variável é obrigatória.

## Deploy (Render + Supabase)

1. Web Service a partir do `Dockerfile`, região **Virginia (US East)** (a mesma do Supabase).
2. Variáveis de `.env.example` (no mínimo `DATABASE_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_PRIVATE_KEY`,
   `INTERNAL_KEY`, `ADMIN_PASSWORD`).
3. Health check em `/actuator/health`. Defina `DB_SCHEMA=usuarios`: no Supabase o schema `auth` já existe (é o do Supabase Auth) e o Flyway recusa migrar nele. O Flyway cria o schema na primeira inicialização.
