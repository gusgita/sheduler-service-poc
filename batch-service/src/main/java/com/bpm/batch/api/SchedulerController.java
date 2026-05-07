package com.bpm.batch.api;

import com.bpm.batch.domain.CustomerStaging;
import com.bpm.batch.repository.CustomerStagingRepository;
import com.bpm.batch.service.BatchLaunchService;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.batch.core.JobExecution;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Validated
public class SchedulerController {

    private final BatchLaunchService batchLaunchService;
    private final CustomerStagingRepository customerStagingRepository;
    private final ConcurrentHashMap<String, Map<String, Object>> executionStatus = new ConcurrentHashMap<>();

    public SchedulerController(
        BatchLaunchService batchLaunchService,
        CustomerStagingRepository customerStagingRepository
    ) {
        this.batchLaunchService = batchLaunchService;
        this.customerStagingRepository = customerStagingRepository;
    }

    @PostMapping("/batch/customer-import/launch")
    public ResponseEntity<Map<String, Object>> launchCustomerImport(@RequestBody(required = false) LaunchRequest request) {
        String source = request != null && request.source() != null ? request.source() : "api";
        String correlationId = request != null && request.correlationId() != null
            ? request.correlationId()
            : "manual-" + Instant.now().toEpochMilli();
        executionStatus.put(correlationId, Map.of(
            "correlationId", correlationId,
            "status", "RUNNING",
            "startedAt", Instant.now().toString(),
            "source", source,
            "type", "customer-import"
        ));

        CompletableFuture.runAsync(() -> runCustomerImport(source, correlationId));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId, "status", "DISPATCHED"));
    }

    @GetMapping("/batch/executions/{correlationId}")
    public ResponseEntity<Map<String, Object>> executionStatus(@PathVariable String correlationId) {
        Map<String, Object> status = executionStatus.get(correlationId);
        if (status == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(status);
    }

    @PostMapping("/staging/seed")
    public Map<String, Object> seedStaging(@Valid @RequestBody SeedRequest request) {
        List<CustomerStaging> entities = request.customers().stream()
            .map(in -> {
                CustomerStaging staging = new CustomerStaging();
                staging.setExternalId(in.externalId());
                staging.setFullName(in.fullName());
                staging.setEmail(in.email());
                staging.setBirthday(in.birthday());
                staging.setProcessed(false);
                staging.setStatus(CustomerStaging.STATUS_NEW);
                staging.setClaimToken(null);
                staging.setClaimedAt(null);
                staging.setErrorMessage(null);
                return staging;
            })
            .toList();
        customerStagingRepository.saveAll(entities);
        return Map.of("inserted", entities.size());
    }

    @GetMapping("/staging/pending-count")
    public Map<String, Object> pendingCount() {
        return Map.of("pending", customerStagingRepository.countByProcessedFalse());
    }

    @PostMapping("/staging/retry-failed")
    public Map<String, Object> retryFailedStaging() {
        int retried = customerStagingRepository.retryFailedRows();
        return Map.of("retried", retried);
    }

    private void runCustomerImport(String source, String correlationId) {
        try {
            JobExecution execution = batchLaunchService.launchCustomerImport(source);
            executionStatus.put(correlationId, Map.of(
                "correlationId", correlationId,
                "status", execution.getStatus().name(),
                "source", source,
                "type", "customer-import",
                "jobExecutionId", execution.getId(),
                "finishedAt", Instant.now().toString()
            ));
        } catch (Exception ex) {
            executionStatus.put(correlationId, Map.of(
                "correlationId", correlationId,
                "status", "FAILED",
                "source", source,
                "type", "customer-import",
                "error", ex.getMessage(),
                "finishedAt", Instant.now().toString()
            ));
        }
    }

    public record LaunchRequest(String source, String correlationId) {
    }

    public record SeedRequest(@NotEmpty List<SeedCustomer> customers) {
    }

    public record SeedCustomer(
        @NotBlank String externalId,
        @NotBlank String fullName,
        @NotBlank String email,
        LocalDate birthday
    ) {
    }
}
