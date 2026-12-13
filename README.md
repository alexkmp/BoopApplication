# BoopApplication

A pet-care service marketplace built as a microservice system on Java 25 and Spring Boot 4.

Pet owners use the marketplace to find pet sitters, vets, and other specialists, keep a pet diary with medical examinations and actions, and manage their pets' profiles. Pet-care specialists offer services, list specializations and work experience, and bid on job requests posted by owners.

## Architecture

The system is split by domain. Owners and specialists each have their own API gateway and BFF; domain services communicate asynchronously through Kafka and synchronously through REST or gRPC. All services are stateless Spring MVC applications running on virtual threads.

```text
client
  │  HTTPS + OAuth2
  ▼
owner-gateway / specialist-gateway
  │
  ▼
bff-owner / bff-specialist
  │  REST + gRPC
  ├──────────────► pet-owners / pet-specialists / service-marketplace
  ├──────────────► file-storage
  └──────────────► keycloak-admin ──► Keycloak Admin API

pet-owners / pet-specialists / service-marketplace ──► Kafka
service-marketplace ──► transactional outbox ──► Kafka
```

### Modules (see `settings.gradle`)

| Module | Type | Purpose |
|---|---|---|
| `boop-api` | library | Shared API: protobuf schemas (`message-types.proto`, `keycloak-admin.proto`), generated gRPC stubs, OpenAPI contracts |
| `boop-core` | library | Shared infrastructure: Kafka topics and error handling, Redis caching, Jackson and exception configuration, ingress protection (rate limiter/bulkhead), Keycloak API client |
| `boop-security-oauth2` | library | JWT converter and token utilities for Keycloak (OAuth2 resource server) |
| `boop-owner-gateway` | gateway | Spring MVC gateway for owners with TLS, OAuth2, and resilience4j circuit breakers (port 8443) |
| `boop-specialist-gateway` | gateway | Spring MVC gateway for specialists (port 8444 on the host, 8443 in the container) |
| `boop-bff-owner` | BFF | Backend-for-frontend for owners: aggregates domain services over `RestClient`, OAuth2 client + resource server, Kafka, circuit breakers |
| `boop-bff-specialist` | BFF | Backend-for-frontend for specialists, same stack |
| `boop-pet-owners` | domain service | Owner and pet data: PetOwner, Pet, PetBreed, Note (diary), MedicalExamination, MedicalAction; JPA/PostgreSQL, Redis cache |
| `boop-pet-specialists` | domain service | Specialist data: PetSpecialist, Specialization, SpecialistService, WorkExperience; JPA/PostgreSQL, Redis cache |
| `boop-service-marketplace` | domain service | Marketplace: ServiceClaim, SpecialistBid, ServiceReview; transactional outbox (OutboxEvent + OutboxPoller) for reliable Kafka publishing |
| `boop-file-storage-service` | domain service | File storage: metadata in PostgreSQL, content in an S3-compatible store (floci) via `S3Template` |
| `boop-keycloak-admin` | service | Keycloak administration exposed as a gRPC service; contract in `boop-api` |

### Inter-service communication

- **Kafka** (3-broker KRaft cluster) — asynchronous events. Topics: `owner-topic`, `specialist-topic`, `service-marketplace-topic` (3 partitions, 3 replicas each) plus `service-marketplace-topic-dlt`. Consumer groups include `byLogin`, `updated`, `deleted`, `pet-owners`, and `pet-specialists`. Events (`com.boop.event.*`) are JSON with type headers.
- **REST** — BFF-to-domain calls use `RestClient` with resilience4j circuit breakers and timeouts.
- **gRPC** (`net.devh` grpc-spring-boot-starter) — synchronous calls such as BFF to `boop-keycloak-admin`.
- **S3 (floci)** — file content for `boop-file-storage-service`; metadata stays in PostgreSQL. Endpoint is `http://localhost:4566` on the host and `http://floci-aws:4566` in Docker. Swagger UI: `/file-storage/openapi/swagger-ui.html`.
- **Transactional outbox** in the marketplace: events are written alongside business data and published by a poller; failures are routed to the DLT.

## Data and storage

PostgreSQL runs one instance with four databases and dedicated roles:

- `pet_owner_db` / `boop_pet_owner`
- `pet_specialist_db` / `boop_pet_specialist`
- `pet_service_marketplace_db` / `boop_service_marketplace`
- `file_storage_db` / `boop_file_storage`

Roles and databases are initialized by `postgres/init-scripts/01-init.sql`. Each domain service owns its schema and applies Liquibase changelogs at startup. Redis caches lookups with configurable TTLs (`redis.ttl.*`). File content is stored in floci; metadata remains in PostgreSQL.

Persistent local data is bind-mounted under `./data/<name>` (PostgreSQL, Redis, Keycloak, Kafka, OpenSearch, Prometheus, Grafana, floci). The directory is git-ignored.

## Security

Keycloak (realm `boop-app-realm`) is the OIDC provider. Gateways act as OAuth2 clients and resource servers; domain services are resource servers using the JWT converter from `boop-security-oauth2`. `boop-keycloak-admin` wraps the Keycloak Admin API behind gRPC.

## Observability

- **Traces — Jaeger v2.** All services export OTLP to `http://jaeger:4318/v1/traces`; sampling is 100%. Jaeger all-in-one provides the UI at `http://127.0.0.1:16686`, trace search, and System Architecture / Deep Dependency Graph service maps. Storage is in-memory: traces are lost when Jaeger restarts.
- **Metrics — Prometheus + Grafana.** Actuator exposes `health,info,prometheus` on an internal management port per service. Prometheus scrapes all services plus PostgreSQL, Redis, and Kafka exporters; Grafana is available at `http://127.0.0.1:3000` with `Boop — Metrics` (application/JVM) and `Boop — Infrastructure` (database, cache, broker) dashboards.
- **Logs — Logstash + OpenSearch.** JSON logs go to Logstash, then to OpenSearch (`app-logs-*`). OpenSearch Dashboards: `http://127.0.0.1:5601`.
- **Management ports are internal only:** BFF owner 9091, BFF specialist 9092, owners 9093, specialists 9094, marketplace 9095, file storage 9096, owner gateway 9097, specialist gateway 9098, keycloak-admin 9099.

## Infrastructure (`docker-compose.yml`)

Supporting services: Jaeger, PostgreSQL, Redis, Keycloak, 3-node Kafka + Kafka UI, OpenSearch + Dashboards, Logstash, Prometheus, Grafana, PostgreSQL/Redis/Kafka exporters, and floci S3.

| Entry point | Address |
|---|---|
| Owner gateway | `https://localhost:8443` |
| Specialist gateway | `https://localhost:8444` |
| Service marketplace | `http://localhost:8088` |
| File storage | `http://localhost:8089` |
| Keycloak | `http://localhost:8080` |
| Kafka UI | `http://localhost:8082` |
| OpenSearch | `http://localhost:9200` |
| OpenSearch Dashboards | `http://localhost:5601` |
| Prometheus | `http://127.0.0.1:9090` |
| Grafana | `http://127.0.0.1:3000` |
| Jaeger UI | `http://127.0.0.1:16686` |
| floci S3 | `http://localhost:4566` |

Application images are built from each module's Dockerfile and share configuration mounted from `config-rep/`. Secrets (PostgreSQL/Redis/Keycloak passwords, SSL keystore) come from a local `.env` file.

### PostgreSQL monitoring credentials

The `postgres-exporter` connects as the read-only monitoring role `boop_monitor`. Set `POSTGRES_MONITOR_PASSWORD` in `.env`; there is no built-in default. The same variable is used by `postgres/init-scripts/02-monitoring.sh`, which creates the role, grants `pg_monitor`, and grants `CONNECT` on all four application databases when PostgreSQL initializes a fresh data directory. On an existing `./data/postgres-data`, create the role and grant manually using the SQL in that script.

## Tech stack

Java 25, Spring Boot 4.0.6, Spring Cloud 2025.1.1, Spring MVC + virtual threads, Spring Cloud Gateway Server MVC, gRPC + protobuf, Kafka (KRaft), PostgreSQL + Spring Data JPA (+ hypersistence-utils) + Liquibase, Redis, Keycloak / OAuth2 / JWT, Lombok, springdoc-openapi (Swagger UI), Micrometer + Prometheus + Jaeger (OTLP), OpenSearch + Logstash, Docker Compose.

## Build and run

```bash
./gradlew build          # build all modules
docker compose up -d     # infrastructure + application services
```

For a local run, Java 25 and Docker are required. Create `.env` with the required passwords/secrets before starting the stack, including `POSTGRES_MONITOR_PASSWORD` for the infrastructure exporters. The first start also initializes PostgreSQL databases, Kafka topics, and OpenSearch.

Useful test commands:

```bash
./gradlew testAll
./gradlew integrationTestAll
```

## Notes

- OpenSearch and OpenSearch Dashboards run with the security plugin disabled — development only.
- Keycloak and Kafka must be ready before dependent services start; restart the affected application services after infrastructure restarts.
- Jaeger uses memory storage, so traces do not survive a Jaeger restart.
- The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) is committed; use `./gradlew`. `sql_scripts/` is excluded from version control via `.gitignore`.
