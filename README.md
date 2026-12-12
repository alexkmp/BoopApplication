# BoopApplication

A pet-care service marketplace built as a microservice system on Java 25 and Spring Boot 4.

Pet owners can use the service marketplace to find pet sitters, vets, and other specialists, keep a pet diary with medical examinations and actions, and manage their pets' profiles. Pet-care specialists can offer their services, list specializations and work experience, and bid on job requests posted by pet owners.

## Architecture

The project is split by domain: owners and specialists each get their own BFF service and API gateway, while the domain services communicate asynchronously via Kafka and synchronously via gRPC.

### Modules (see `settings.gradle`)

| Module | Type | Purpose |
|---|---|---|
| `boop-api` | library | Shared API: protobuf schemas (`message-types.proto`, `keycloak-admin.proto`), generated gRPC stubs, OpenAPI contracts |
| `boop-core` | library | Shared infrastructure: Kafka topics and error handling, Redis caching, Jackson config, exception handling, Keycloak API client |
| `boop-security-oauth2` | library | JWT converter and token utilities for Keycloak (OAuth2 resource server) |
| `boop-owner-gateway` | gateway | Spring Cloud Gateway for owners with TLS, OAuth2, and resilience4j circuit breakers (port 8443) |
| `boop-specialist-gateway` | gateway | Spring Cloud Gateway for specialists (port 8444) |
| `boop-bff-owner` | BFF | Backend-for-frontend for owners: aggregates domain services, OAuth2 client + resource server, Kafka |
| `boop-bff-specialist` | BFF | Backend-for-frontend for specialists, same stack |
| `boop-pet-owners` | domain service | Owner and pet data: PetOwner, Pet, PetBreed, Note (diary), MedicalExamination, MedicalAction; JPA/PostgreSQL, Redis cache |
| `boop-pet-specialists` | domain service | Specialist data: PetSpecialist, Specialization, SpecialistService, WorkExperience; JPA/PostgreSQL, Redis cache |
| `boop-service-marketplace` | domain service | Marketplace: ServiceClaim, SpecialistBid, ServiceReview; uses the transactional outbox pattern (OutboxEvent + OutboxPoller) for reliable Kafka publishing |
| `boop-file-storage-service` | domain service | User file storage: metadata in PostgreSQL (document_name, description, document_type, user_id, mime_type, file_size), file content in an S3-compatible store (floci) via S3Template |
| `boop-keycloak-admin` | service | Keycloak administration exposed as a gRPC service, contract defined in `boop-api` |

### Inter-service communication

- **Kafka** (3-broker KRaft cluster) — asynchronous events. Topics: `owner-topic`, `specialist-topic`, `service-marketplace-topic` (3 partitions, 3 replicas each) plus a `service-marketplace-topic-dlt` dead letter topic. Consumer groups include `byLogin`, `updated`, `deleted`, `pet-owners`, `pet-specialists`. Events (`com.boop.event.*`) are serialized as JSON with type headers.
- **gRPC** (`net.devh` grpc-spring-boot-starter) — synchronous calls, e.g. BFF to `boop-keycloak-admin` for user management.
- **S3 (floci)** — file storage for `boop-file-storage-service`: file content in an S3-compatible store (endpoint `http://localhost:4566`, `http://floci-aws:4566` in the docker profile), metadata in PostgreSQL. API contract is `FileStorageOperations` in `boop-api`; Swagger UI at `/file-storage/openapi/swagger-ui.html`.
- **Transactional outbox** in the marketplace: events are stored in the database alongside business data and published by a poller; failures go to the DLT.

### Data

PostgreSQL with separate roles and databases per domain (`boop_pet_owner`, `boop_pet_specialist`, `boop_service_marketplace`; created via `postgres/init-scripts/init.sql`). Each domain service manages its schema with Liquibase; changelogs are applied at application startup. Redis caches lookups with configurable TTLs (`redis.ttl.*`).

### Security

Keycloak (realm `boop-app-realm`) is the OIDC provider. Gateways act as OAuth2 clients and resource servers; domain services are resource servers with the JWT converter from `boop-security-oauth2`. `boop-keycloak-admin` wraps the Keycloak Admin API behind gRPC.

### Observability

- **Jaeger v2** — distributed tracing via OTLP (Micrometer Tracing, 100% sampling), UI `http://127.0.0.1:16686`
- **Prometheus** — metrics via micrometer-registry-prometheus and actuator
- **Logging** — JSON logs (logstash-logback-encoder) → **Logstash** → **OpenSearch** with Dashboards (port 5601) and an ISM retention policy

## Infrastructure (`docker-compose.yml`)

Supporting services: Jaeger (16686), PostgreSQL (5432), Redis (6379), Keycloak (8080), 3-node Kafka + Kafka UI (8082), OpenSearch (9200) + Dashboards (5601) + Logstash (5044). Application services are built from each module's Dockerfile and share configuration mounted from `config-rep/`. Secrets (PostgreSQL/Redis/Keycloak passwords, SSL keystore) come from a `.env` file.

## Tech stack

Java 25, Spring Boot 4.0.6, Spring Cloud 2025.1.1, Spring Cloud Gateway, gRPC + protobuf, Kafka (KRaft), PostgreSQL + Spring Data JPA (+ hypersistence-utils) + Liquibase, Redis, Keycloak / OAuth2 / JWT, Lombok, springdoc-openapi (Swagger UI), Micrometer + Prometheus + Jaeger (OTLP), OpenSearch + Logstash, Docker Compose.

## Build and run

```bash
./gradlew build          # build all modules
docker compose up -d     # infrastructure + application services
```

Key ports: owner gateway 8443, specialist gateway 8444, service marketplace 8088, file storage 8089, Keycloak 8080, Kafka UI 8082, OpenSearch Dashboards 5601, Jaeger UI 16686.

## Notes

- OpenSearch and Dashboards run with the security plugin disabled — for development only.
- The Gradle wrapper and `sql_scripts/` are excluded from version control via `.gitignore`; a local Gradle installation is required.
