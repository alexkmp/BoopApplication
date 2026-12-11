# Stage 1: extract the fat jar into layers (Spring Boot 3.3+ / 4.x 'tools' jarmode)
FROM eclipse-temurin:25-jre-noble AS builder
WORKDIR /builder
ADD ./build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted

# Stage 2: assemble the extracted application and train a CDS archive
FROM eclipse-temurin:25-jre-noble AS optimizer
WORKDIR /application
COPY --from=builder /builder/extracted/dependencies/ ./
COPY --from=builder /builder/extracted/spring-boot-loader/ ./
COPY --from=builder /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder /builder/extracted/application/ ./
# Training run: boot the app once and record the loaded classes into app.jsa.
# Infra-dependent behaviour is relaxed so the run succeeds without DB/Kafka/S3;
# if it still fails, "|| true" keeps the build going and the entrypoint below
# simply runs without the archive.
RUN java -XX:+UseCompactObjectHeaders -XX:ArchiveClassesAtExit=app.jsa \
      -Dspring.liquibase.enabled=false \
      -Dspring.datasource.url=jdbc:postgresql://localhost:5432/train \
      -Dspring.datasource.username=train \
      -Dspring.datasource.password=train \
      -Dspring.datasource.hikari.initialization-fail-timeout=-1 \
      -Dspring.kafka.admin.fail-fast=false \
      -Dspring.context.exit=onRefresh \
      -jar app.jar || true

# Stage 3: final runtime image
FROM eclipse-temurin:25-jre-noble
WORKDIR /application
COPY --from=optimizer /application/ ./

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "if [ -f /application/app.jsa ]; then exec java -XX:SharedArchiveFile=/application/app.jsa -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=60 -jar app.jar; else exec java -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=60 -jar app.jar; fi"]
