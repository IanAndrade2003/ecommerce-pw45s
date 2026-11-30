# MyDrugs — Administração de e-commerce

Aplicação de e-commerce com área administrativa, API REST em Spring Boot 4 / Java 21 e interface web em React + TypeScript.

## Requisitos

- Java 21
- Node.js 22+
- Docker Desktop com Docker Compose
- Git

## Executar com Docker Compose

Na raiz do repositório:

```bash
docker compose up --build
```

Serviços disponíveis:

- Frontend: http://localhost:5173
- API: http://localhost:8084
- Swagger UI: http://localhost:8084/swagger-ui.html
- Mailpit: http://localhost:8025
- PostgreSQL: localhost:5432

O Compose inicia PostgreSQL, Mailpit, backend e frontend. As migrações Flyway são executadas automaticamente quando a API inicia. Os arquivos enviados são armazenados no volume persistente `uploads_data`.

A conta administrativa inicial do ambiente local é configurada pelas variáveis do serviço backend no `docker-compose.yml`. Os valores presentes no arquivo são apenas para desenvolvimento local e devem ser substituídos antes de qualquer implantação pública.

Para encerrar os serviços:

```bash
docker compose down
```

Para remover também os dados persistidos do banco e os anexos locais:

```bash
docker compose down -v
```

## Executar sem Docker

Inicie um PostgreSQL e configure:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `APP_ADMIN_USERNAME`
- `APP_ADMIN_PASSWORD`
- `APP_ADMIN_EMAIL`
- `JWT_SECRET`
- `SPRING_MAIL_HOST`
- `SPRING_MAIL_PORT`
- `APP_STORAGE_LOCATION`

No Windows PowerShell, configure as variáveis e execute:

```powershell
$env:APP_ADMIN_USERNAME="admin"
$env:APP_ADMIN_PASSWORD="DefinaUmaSenhaForte"
$env:APP_ADMIN_EMAIL="admin@seudominio.com"
$env:JWT_SECRET="defina-uma-chave-secreta-com-pelo-menos-64-caracteres"
.mvnw.cmd spring-boot:run
```

Em outro terminal:

```bash
cd client
npm install
npm run dev
```

## Cadastro e perfis

O cadastro público exige nome, usuário, e-mail e senha. Toda conta nova começa desativada e sem perfil, portanto não consegue entrar até que um ADMIN atribua um perfil e ative o acesso.

Perfis disponíveis:

- `ADMIN`: acesso administrativo completo, inclusive gestão de usuários e auditoria.
- `OPERADOR`: consulta o dashboard e os pedidos, altera status e envia anexos.
- `VISUALIZADOR`: consulta o dashboard, pedidos e anexos sem alterar dados.

Endpoints de usuários:

- `POST /users`: cadastro público.
- `GET /admin/users`: lista usuários (ADMIN).
- `PUT /admin/users/{id}/access`: atribui perfil e ativa/desativa usuário (ADMIN).

Exemplo de ativação:

```json
{
  "enabled": true,
  "role": "OPERADOR"
}
```

## Pedidos

Ciclo de status:

`AGUARDANDO_PAGAMENTO → PAGO → EM_SEPARACAO → EM_TRANSPORTE → ENTREGUE`

O cancelamento é permitido antes do encerramento. `ENTREGUE` e `CANCELADO` são estados finais. A API rejeita transições fora do fluxo. Para mudar para `EM_TRANSPORTE`, deve existir uma nota fiscal em PDF anexada ao pedido. O código de rastreio é opcional.

Endpoints administrativos:

- `GET /admin/dashboard`: total de pedidos por status e valor vendido mensal nos últimos 12 meses.
- `GET /admin/orders`: listagem paginada, com filtros opcionais `status`, `customer`, `fromDate` e `toDate`.
- `GET /admin/orders/{id}`: detalhes, itens, anexos e histórico.
- `PATCH /admin/orders/{id}/status`: altera o status respeitando as transições.
- `POST /admin/orders/{id}/attachments`: envia arquivo multipart com campos `file` e `type`.
- `GET /admin/orders/{id}/attachments/{attachmentId}`: baixa um anexo.
- `GET /admin/audit`: consulta registros de auditoria (ADMIN).

Tipos de anexo: `NOTA_FISCAL`, `COMPROVANTE` e `OUTRO`. São aceitos PDF, PNG e JPEG, com tamanho máximo de 10 MB. Nota fiscal aceita somente PDF.

A cada alteração de status, a aplicação registra o usuário, data, status anterior e novo status, tenta enviar um e-mail ao cliente e registra o resultado do envio na auditoria. No ambiente Docker, as mensagens podem ser visualizadas no Mailpit.

## Banco de dados e documentação

- PostgreSQL como banco principal.
- Flyway para versionamento do esquema em `src/main/resources/db/migration`.
- Hibernate configurado com `ddl-auto=validate`.
- OpenAPI 3 e Swagger UI em `/swagger-ui.html`.
- Tratamento global de erros com `@RestControllerAdvice`.
- Paginação e ordenação de pedidos realizadas no servidor.

## Verificação automatizada

O GitHub Actions executa os testes do backend e a compilação TypeScript/Vite do frontend em pushes para a branch de trabalho e em pull requests para `main`.
# ecommerce-pw45s
