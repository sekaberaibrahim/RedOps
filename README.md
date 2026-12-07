# RedOps Enterprise

RedOps Enterprise is being developed as a modular-monolith offensive security and continuous exposure management platform.

## Implemented in Phase 1

- Spring Boot 3.5 REST backend using Java 21
- PostgreSQL foundation
- Flyway migration `V1__foundation.sql`
- `/api/v1/health` health endpoint
- React and TypeScript Vite frontend shell
- Docker Compose for PostgreSQL, backend and frontend
- Centralised CORS configuration
- Initial unit tests

## Repository structure

```text
C:\RedOps\RedOps
├── src/main/java/com/redops       Spring Boot backend
├── src/main/resources             Configuration and Flyway migrations
├── src/test/java/com/redops       Backend tests
├── frontend                      React TypeScript application
├── docker-compose.yml            Local full-stack environment
├── Dockerfile                    Backend container image
└── pom.xml                       Maven configuration
```

## Local requirements

- Java 21
- Docker Desktop with Linux containers
- IntelliJ IDEA
- Node.js 22 or later (optional for Vite development outside Docker)

## Run with Docker Compose

PowerShell:

```powershell
Set-Location C:\RedOps\RedOps
Copy-Item .env.example .env
docker compose up --build
```

Open:

- Frontend: `http://localhost:5173`
- Backend health: `http://localhost:8080/api/v1/health`
- PostgreSQL: `localhost:5432`

Stop:

```powershell
docker compose down
```

Remove local database data:

```powershell
docker compose down -v
```

## Run without Docker

Start PostgreSQL locally and set configuration:

```powershell
$env:REDOPS_DB_URL='jdbc:postgresql://localhost:5432/redops'
$env:REDOPS_DB_USERNAME='redops'
$env:REDOPS_DB_PASSWORD='your-local-password'

$env:JAVA_HOME='C:\Program Files\JetBrains\IntelliJ IDEA 2026.3.1\jbr'
& 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.3.1\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' spring-boot:run
```

Frontend:

```powershell
Set-Location C:\RedOps\RedOps\frontend
npm install
npm run dev
```

## Verification

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/health
```

## Current limitations

- Authentication and organisation management are planned, not implemented.
- Active security testing is not exposed before engagement and scope controls exist.
- The displayed frontend status comes from the real health endpoint and contains no fabricated security metrics.

## Enterprise implementation status

Implemented in the current foundation:

- PostgreSQL multi-module enterprise schema and Flyway migrations
- Basic Spring Security HTTP authentication
- Tenant context validation and tenant-isolated asset/report APIs
- Asset registration and listing
- Engagement and controlled scan-queue APIs
- Deny-by-default scope, approval, testing-window and excluded-target validation
- Findings and evidence metadata APIs
- Audit trail persistence
- Executive summary data computed from PostgreSQL
- React enterprise shell with real tenant, asset, finding and engagement views
- Docker Compose full-stack deployment
- Maven tests and GitHub Actions build workflow

Still requiring production integration:

- Database-backed users, MFA and SSO/SAML/OIDC
- Redis job coordination and worker process
- Actual controlled scan execution and cancellation
- Protected object storage for evidence
- PDF/CSV/Excel report generation
- Compliance frameworks and integrations
- Kubernetes deployment and production observability

The platform is deny-by-default: an engagement must be approved, in its testing window, and include the target in scope before a scan can be queued.

## Latest implemented increment

- Database-backed RBAC roles and permission catalog
- Tenant-scoped role assignment APIs
- MFA enrollment foundation
- Engagement scope detail and approval APIs
- Finding lifecycle transition history
- Asset and engagement creation workflows in React
- Redis infrastructure for future queue and caching coordination
- Migration V5 for RBAC, MFA and lifecycle data

The cryptographic TOTP verification implementation and Redis worker queue remain integration-bound. The MFA endpoint clearly rejects unconfigured provider verification rather than claiming verification is complete.
