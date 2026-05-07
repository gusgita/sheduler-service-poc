package com.bpm.scheduler.api;

import com.bpm.scheduler.service.BatchServiceClient;
import com.bpm.scheduler.service.CustomerStagingFtpImportService;
import com.bpm.scheduler.service.SchedulerManagementService;
import java.util.concurrent.CompletableFuture;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.quartz.SchedulerException;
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
    private final BatchServiceClient batchServiceClient;
    private final CustomerStagingFtpImportService ftpImportService;

    public SchedulerController(
        SchedulerManagementService schedulerManagementService,
        BatchServiceClient batchServiceClient,
        CustomerStagingFtpImportService ftpImportService
    ) {
        this.schedulerManagementService = schedulerManagementService;
        this.batchServiceClient = batchServiceClient;
        this.ftpImportService = ftpImportService;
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
    public ResponseEntity<Map<String, Object>> launchCustomerImport(@RequestBody(required = false) LaunchRequest request) {
        String source = request != null && request.source() != null ? request.source() : "api";
        String correlationId = UUID.randomUUID().toString();
        batchServiceClient.launchCustomerImport(source, correlationId);
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId, "status", "DISPATCHED"));
    }

    @PostMapping("/batch/staging/ftp-import")
    public ResponseEntity<Map<String, Object>> launchFtpImport() {
        String correlationId = UUID.randomUUID().toString();
        CompletableFuture.runAsync(() -> {
            try {
                ftpImportService.importFromFtp();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId, "status", "DISPATCHED"));
    }

    public record LaunchRequest(String source) {
    }
}
