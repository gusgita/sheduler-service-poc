# Scheduler Service POC

Spring Boot POC demonstrating Quartz job scheduling and Spring Batch processing with MySQL and JPA.

## Stack

- Java 21
- Spring Boot 3.3.x
- Quartz Scheduler (JDBC job store)
- Spring Batch
- Spring Data JPA
- MySQL 8
- Flyway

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

## Run Locally

1. Start MySQL:

```bash
docker compose up -d
```

2. Run app:

```bash
./mvnw spring-boot:run
```

If Maven Wrapper is unavailable in your environment, use:

```bash
mvn spring-boot:run
```

## API Examples

List jobs:

```bash
curl -s http://localhost:8080/api/scheduler/jobs
```

Trigger on-demand Quartz job (batch launcher):

```bash
curl -X POST http://localhost:8080/api/scheduler/jobs/batchLaunchJob/trigger
```

Seed staging records:

```bash
curl -X POST http://localhost:8080/api/staging/seed \
  -H "Content-Type: application/json" \
  -d '{
    "customers": [
      {"externalId":"C-1001","fullName":"Alice Lee","email":"alice@example.com","birthday":"1997-03-15"},
      {"externalId":"C-1002","fullName":"Bob Tan","email":"bob@example.com","birthday":"2012-11-02"}
    ]
  }'
```

Launch batch manually:

```bash
curl -X POST http://localhost:8080/api/batch/customer-import/launch \
  -H "Content-Type: application/json" \
  -d '{"source":"api-manual"}'
```

Pause and resume scheduled job:

```bash
curl -X POST http://localhost:8080/api/scheduler/jobs/heartbeatJob/pause
curl -X POST http://localhost:8080/api/scheduler/jobs/heartbeatJob/resume
```

## Notes

- Quartz and Spring Batch metadata tables are initialized automatically on startup for this POC.
- Flyway manages domain tables under src/main/resources/db/migration.
- FTP staging file is provided at ftp-data/customers.csv and mounted into the ftp container.
- This service is microservice-ready for container deployment and exposes actuator health endpoints.
