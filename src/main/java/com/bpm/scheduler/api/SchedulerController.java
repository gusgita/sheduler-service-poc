package com.bpm.scheduler.api;

import com.bpm.scheduler.domain.CustomerStaging;
import com.bpm.scheduler.repository.CustomerStagingRepository;
import com.bpm.scheduler.service.BatchLaunchService;
import com.bpm.scheduler.service.SchedulerManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.quartz.SchedulerException;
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

    private final SchedulerManagementService schedulerManagementService;
    private final BatchLaunchService batchLaunchService;
    private final CustomerStagingRepository customerStagingRepository;

    public SchedulerController(
        SchedulerManagementService schedulerManagementService,
        BatchLaunchService batchLaunchService,
        CustomerStagingRepository customerStagingRepository
    ) {
        this.schedulerManagementService = schedulerManagementService;
        this.batchLaunchService = batchLaunchService;
        this.customerStagingRepository = customerStagingRepository;
    }

    @GetMapping("/scheduler/jobs")
    public List<Map<String, Object>> jobs() throws SchedulerException {
        return schedulerManagementService.listJobs();
    }

    @PostMapping("/scheduler/jobs/{jobName}/trigger")
    public ResponseEntity<Void> triggerNow(@PathVariable String jobName, @RequestBody(required = false) Map<String, Object> payload)
        throws SchedulerException {
        schedulerManagementService.triggerNow(jobName, payload);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/scheduler/jobs/{jobName}/pause")
    public ResponseEntity<Void> pause(@PathVariable String jobName) throws SchedulerException {
        schedulerManagementService.pauseJob(jobName);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/scheduler/jobs/{jobName}/resume")
    public ResponseEntity<Void> resume(@PathVariable String jobName) throws SchedulerException {
        schedulerManagementService.resumeJob(jobName);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/batch/customer-import/launch")
    public Map<String, Object> launchCustomerImport(@RequestBody(required = false) LaunchRequest request) throws Exception {
        String source = request != null && request.source() != null ? request.source() : "api";
        JobExecution execution = batchLaunchService.launchCustomerImport(source);
        return Map.of("jobExecutionId", execution.getId(), "status", execution.getStatus().name());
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

    public record LaunchRequest(String source) {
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
