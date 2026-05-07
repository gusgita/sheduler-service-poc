# Scheduler Service POC

Spring Boot POC demonstrating Quartz scheduling and Spring Batch execution as a microservice topology in one repository:

- `scheduler-service`: clustered Quartz scheduler that dispatches batch execution requests via REST.
- `batch-service`: Spring Batch execution service that runs import/dedup/summary jobs.
- `eureka-server`: service registry for discovery-based routing.
- `api-gateway`: single entry point for scheduler and batch APIs.
- `admin-server`: Spring Boot Admin UI for service monitoring.

## Stack

- Java 21
- Spring Boot 3.3.x
- Quartz Scheduler (JDBC job store)
- Spring Batch
- Spring Data JPA
- MySQL 8
- Flyway
- Spring Cloud Netflix Eureka
- Spring Cloud Gateway
- Spring Boot Admin

## Sample Jobs and Trigger Types

1. heartbeatJob
- Trigger: SimpleTrigger
- Purpose: periodic heartbeat execution every 60 seconds.

2. dailyReportJob
- Trigger: CronTrigger
- Purpose: criteria-based reporting (reportType, tenant) every 2 minutes.

3. retentionCleanupJob
- Trigger: CalendarIntervalTrigger
- Purpose: periodic cleanup of old audit records.

4. batchLaunchJob
- Trigger: on-demand trigger using REST endpoint
- Purpose: launches Spring Batch customer import job with unique JobParameters.

## Spring Batch Job

- Job name: customerStagingImportJob
- Step 1 (tasklet): import customer rows from FTP CSV into customer_staging table.

- Job name: customerImportJob
- Step 1 (chunk): read unprocessed customer staging rows, validate/transform, write to customer table.
- Rule: only customers with valid email and age >= app.customer.import.minimum-age are imported.
- Step 2 (tasklet): write summary audit information.

## Run Locally (Docker, Recommended)

1. Build and start all services:

```bash
docker compose up -d --build
```

2. Verify service registration and monitoring (open in browser):

```bash
http://localhost:8761
http://localhost:8090
```

3. Use API Gateway as the public API entrypoint (open in browser):

```bash
http://localhost:8000
```

Default ports:

- API Gateway: `http://localhost:8000`
- Eureka Server: `http://localhost:8761`
- Spring Boot Admin: `http://localhost:8090`
- Scheduler service (direct): `http://localhost:8080`
- Batch service (direct): `http://localhost:8081`

## Run Locally (Without Docker)

Start services in this order:

1. Eureka server

```bash
mvn -pl eureka-server spring-boot:run
```

2. Spring Boot Admin server

```bash
mvn -pl admin-server spring-boot:run
```

3. Batch service

```bash
mvn -pl batch-service spring-boot:run
```

4. Scheduler service

```bash
mvn -pl scheduler-service spring-boot:run
```

5. API Gateway

```bash
mvn -pl api-gateway spring-boot:run
```

### Start Additional Service Instances

Use the helper script to launch extra Batch or Scheduler nodes:

```bash
./scripts/start-new-instance.sh <batch|scheduler> [port] [profile]
```

Examples:

```bash
./scripts/start-new-instance.sh batch
./scripts/start-new-instance.sh batch 8085 cluster
./scripts/start-new-instance.sh scheduler
./scripts/start-new-instance.sh scheduler 8084 cluster
```

## Run Clustered Mode

Use the `cluster` profile for clustered behavior.

### Option A: Multiple Scheduler Instances + Single Batch Instance (Recommended First)

Best first validation path for Quartz clustering.

1. Start infrastructure:

```bash
docker compose up -d
```

2. Start batch service (terminal 1):

```bash
mvn -pl batch-service spring-boot:run -Dspring-boot.run.profiles=cluster
```

3. Start scheduler instance #1 (terminal 2):

```bash
mvn -pl scheduler-service spring-boot:run -Dspring-boot.run.profiles=cluster -Dspring-boot.run.arguments=--server.port=8080
```

4. Start scheduler instance #2 (terminal 3):

```bash
mvn -pl scheduler-service spring-boot:run -Dspring-boot.run.profiles=cluster -Dspring-boot.run.arguments=--server.port=8082
```

5. Trigger from either scheduler node and verify no duplicate Quartz firing across nodes.

### Option B: Multiple Scheduler Instances + Multiple Batch Instances

Use this to simulate both scheduler and batch horizontal scaling.

1. Start infrastructure:

```bash
docker compose up -d
```

2. Start batch instance #1 (terminal 1):

```bash
mvn -pl batch-service spring-boot:run -Dspring-boot.run.profiles=cluster -Dspring-boot.run.arguments=--server.port=8081
```

3. Start batch instance #2 (terminal 2):

```bash
mvn -pl batch-service spring-boot:run -Dspring-boot.run.profiles=cluster -Dspring-boot.run.arguments=--server.port=8083
```

4. Keep Eureka and API Gateway running; scheduler-to-batch routing is discovery-based (`batch-service`) and load-balanced automatically.

5. Start scheduler instance #1 (terminal 3):

```bash
mvn -pl scheduler-service spring-boot:run -Dspring-boot.run.profiles=cluster -Dspring-boot.run.arguments=--server.port=8080
```

6. Start scheduler instance #2 (terminal 4):

```bash
mvn -pl scheduler-service spring-boot:run -Dspring-boot.run.profiles=cluster -Dspring-boot.run.arguments=--server.port=8082
```

7. Trigger jobs and monitor scheduler logs plus batch logs on both nodes.

## API Examples

List scheduler jobs via API Gateway:

```bash
curl -s http://localhost:8000/scheduler/api/scheduler/jobs
```

Trigger on-demand Quartz job (batch launcher):

```bash
curl -X POST http://localhost:8000/scheduler/api/scheduler/jobs/batchLaunchJob/trigger
```

Manual launch via scheduler proxy:

```bash
curl -X POST http://localhost:8000/scheduler/api/batch/customer-import/launch \
  -H "Content-Type: application/json" \
  -d '{"source":"api-manual"}'
```

Manual launch direct to batch API through Gateway:

```bash
curl -X POST http://localhost:8000/batch/api/batch/customer-import/launch \
  -H "Content-Type: application/json" \
  -d '{"source":"batch-direct","correlationId":"manual-001"}'
```

Check batch execution status by correlation id:

```bash
curl -s http://localhost:8000/batch/api/batch/executions/manual-001
```

Seed staging records:

```bash
curl -X POST http://localhost:8000/batch/api/staging/seed \
  -H "Content-Type: application/json" \
  -d '{
    "customers": [
      {"externalId":"C-1001","fullName":"Alice Lee","email":"alice@example.com","birthday":"1997-03-15"},
      {"externalId":"C-1002","fullName":"Bob Tan","email":"bob@example.com","birthday":"2012-11-02"}
    ]
  }'
```

Pause and resume scheduled job:

```bash
curl -X POST http://localhost:8000/scheduler/api/scheduler/jobs/heartbeatJob/pause
curl -X POST http://localhost:8000/scheduler/api/scheduler/jobs/heartbeatJob/resume
```

## Notes

- Repository is a Maven multi-module project with `scheduler-service`, `batch-service`, `eureka-server`, `api-gateway`, and `admin-server`.
- For clustered/prod-like runs, prefer the `cluster` profile and disable automatic schema initialization.
- Flyway migrations for domain tables are under `batch-service/src/main/resources/db/migration`.
- FTP staging file is provided at ftp-data folder and mounted into the ftp container.
- Services register to Eureka and appear in Spring Boot Admin automatically.
