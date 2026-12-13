# The helpdesk

The sample application of Part II of
[Modern Business Applications in Java](https://icebergsarecool.github.io/publications/modern-business-applications-java/):
a helpdesk for a company's support departments, built as a modular monolith
with Java 25 and Quarkus, a React frontend, and the configuration for the
company's shared services. Each chapter of Part II starts with a table of
the files it builds; this file says how to run them.

## The layout

```text
helpdesk/
├── .github/      the pipeline, the nightly evaluation of the triage model, and Renovate's rules
├── adr/          architecture decision records
├── api/          helpdesk-api.yaml, the OpenAPI contract, and the check for breaking changes
├── backend/      Maven project: shared kernel, platform, four business modules, the app
├── frontend/     React and TypeScript, built with Vite; Vitest and Playwright tests
└── deploy/
    ├── compose/    the whole system on one machine
    ├── helm/       the chart, with values for the test and production environments
    ├── argocd/     the Argo CD applications
    ├── runbooks/   one runbook per alert and log-monitoring rule
    ├── schemas/    the registration of the event schemas
    └── terraform/  Keycloak, Kafka, storage, gateway, Grafana, and log monitoring
```

The pipeline is [`.github/workflows/helpdesk.yml`](.github/workflows/helpdesk.yml)
([Chapter 22](https://icebergsarecool.github.io/publications/modern-business-applications-java/chapters/22-build-and-ship/)).

## What you need

| Tool | For |
| --- | --- |
| Java 25 | The backend. The Maven wrapper brings Maven itself. |
| Docker, or another container runtime | Dev Services in development and tests, and Docker Compose |
| Node.js 24 | The frontend |
| Ollama, with `qwen3:8b` and `mxbai-embed-large` | Optional: the AI features. Without it, tickets have no suggestions, and everything else works. |

## The backend

```console
$ cd backend
$ ./mvnw verify                     # every test: core, adapters, contracts, architecture
$ ./mvnw quarkus:dev -pl app        # dev mode on http://localhost:8080
```

In dev mode, Dev Services start PostgreSQL with pgvector, Kafka, Keycloak
with the realm from `app/src/test/resources/helpdesk-realm.json`, and the S3
storage in containers ([Chapter 11](https://icebergsarecool.github.io/publications/modern-business-applications-java/chapters/11-project-setup/)).
The Dev UI is at http://localhost:8080/q/dev-ui.

`scripts/check-migrations.sh` runs the migrations of the last release
against a fresh PostgreSQL, loads the release's sample data from
`scripts/sample-data/`, and then runs the current migrations over it, as
the pipeline does ([Chapter 20](https://icebergsarecool.github.io/publications/modern-business-applications-java/chapters/20-testing/)).

The evaluation of the triage model needs a real model, so `verify` leaves
it out. With Ollama running, this measures `qwen3:8b` with the cases in
`tickets/adapters/src/evaluation/` and writes a report to
`app/target/evaluation/`:

```console
$ AI_GATEWAY_URL=http://localhost:11434 TRIAGE_MODEL=qwen3:8b \
      ./mvnw verify -Pevaluation -pl app -am
```

## The frontend

```console
$ cd frontend
$ npm ci
$ npm run dev                       # http://localhost:5173, with the backend in dev mode
$ npm test                          # component tests with Vitest
$ npm run generate-api              # after a change to api/helpdesk-api.yaml
```

Vite's development server forwards the API and the login to the backend on
port 8080 ([Chapter 18](https://icebergsarecool.github.io/publications/modern-business-applications-java/chapters/18-react-frontend/)).
Open http://localhost:5173 and log in as one of [the users](#the-users).

## The users

Dev mode and Docker Compose import the same Keycloak realm,
`backend/app/src/test/resources/helpdesk-realm.json`, with these users;
each user's password is the user name:

| User | Role |
| --- | --- |
| `contact-acme` | A customer contact of ACME |
| `contact-globex` | A customer contact of Globex |
| `agent-0815` | A support agent |
| `lead-network` | A team lead |
| `auditor` | An auditor, who reads every ticket and the audit trail |
| `admin` | An administrator of contracts and teams |

## The MCP server in VS Code

The MCP server at `/mcp` gives AI assistants four tools: `find_tickets`,
`get_ticket`, `create_ticket`, and `add_comment`
([Chapter 15](https://icebergsarecool.github.io/publications/modern-business-applications-java/chapters/15-rest-and-mcp/)).
To try them with the agent in VS Code's chat, start the backend in dev
mode and create `.mcp.json` in the root of this repository:

```json
{
  "mcpServers": {
    "helpdesk": {
      "type": "http",
      "url": "http://localhost:8080/mcp",
      "oauthClientId": "assistant-desktop"
    }
  }
}
```

VS Code reads the file when you open this folder and trust it; in
Restricted Mode it starts no servers from the workspace. To have the
server in every window, put the same entry in `~/.copilot/mcp-config.json`
instead.

The server accepts only access tokens. Its first answer is a 401 that
points to its resource metadata, which names Keycloak, so VS Code finds
Keycloak although Dev Services give it a new port at every start
([Chapter 17](https://icebergsarecool.github.io/publications/modern-business-applications-java/chapters/17-security-with-keycloak/)).
`oauthClientId` names the realm's client for assistants: a public client
with PKCE that asks for the user's consent and accepts the loopback
address `http://127.0.0.1:33418/` that VS Code uses for the login.

1. Run **MCP: List Servers**, select `helpdesk`, and choose
   **Start Server**. When VS Code asks you to authenticate, it opens
   Keycloak's login page in your browser.
2. Log in as `contact-acme` or `contact-globex`, and allow the access.
   The tools work on the tickets of the user's organization, so they are
   made for customer contacts.
3. In the Chat view, pick an agent that calls tools, such as **Agent**,
   and ask, for example, "Which of my tickets are still open?" VS Code asks
   before each tool call: choose **Allow Once**.

The token holds only `ticket:read`, `ticket:create`, and `ticket:comment`,
the roles that the client's scope allows, and the audit trail names
`assistant-desktop` as the acting client. **Show Output** in the server's
menu shows VS Code's log of the connection. When you start dev mode again,
Dev Services start a new Keycloak, the helpdesk rejects the old token, and
VS Code must log in again. The realm accepts only the loopback address,
so the login works in VS Code on the desktop, not on vscode.dev.

## The whole system

Docker Compose runs the backend as a container image, behind a small nginx
that stands in for the company's API gateway, with Keycloak, Kafka,
PostgreSQL, LocalStack for the storage, and Grafana's all-in-one image:

```console
$ cd backend && ./mvnw package -pl app -am -DskipTests \
      -Dquarkus.container-image.build=true -Dquarkus.container-image.tag=local \
      -Dquarkus.jib.base-jvm-image=eclipse-temurin:25-jre
$ cd ../frontend && npm ci && npm run build
$ cd ../deploy/compose && docker compose up -d --wait
```

The base image is replaced because the company's approved one,
`registry.example.com/base/java-25-runtime`, exists only inside the
company. Then open http://localhost:8080 and log in as one of
[the users](#the-users).

Grafana runs on http://localhost:3000, and Keycloak's console on
http://localhost:8180 (`admin`, `admin`). The end-to-end tests run against
this system, and create the teams and the customer they need:

```console
$ cd frontend
$ npx playwright install chromium
$ npm run e2e
```

## The company's systems

Everything that names `example.com` stands for a service that another
department runs: the container registry, Keycloak, Kafka and its schema
registry, the storage, the API gateway, the AI gateway, Grafana, log
monitoring, and Argo CD. The Terraform code, the Helm values, the Argo CD
applications, and the release job describe the helpdesk's share of them.
They are validated in the pipeline, and the steps that need the real
services run only where the repository variables say they are reachable.
