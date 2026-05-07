package com.bpm.scheduler.quartz;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.service.BatchServiceClient;
import com.bpm.scheduler.service.JobAuditService;
import com.bpm.scheduler.service.SchedulerJobCatalog;
import java.util.UUID;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

@Component
@DisallowConcurrentExecution
public class BatchLaunchQuartzJob implements Job {

    private final BatchServiceClient batchServiceClient;
    private final JobAuditService jobAuditService;

    public BatchLaunchQuartzJob(BatchServiceClient batchServiceClient, JobAuditService jobAuditService) {
        this.batchServiceClient = batchServiceClient;
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        String triggerKey = context.getTrigger().getKey().toString();
        String correlationId = UUID.randomUUID().toString();
        String source = "quartz:" + triggerKey;

        JobAudit audit = jobAuditService.start(SchedulerJobCatalog.BATCH_LAUNCH_JOB, triggerKey);
        try {
            batchServiceClient.launchCustomerImport(source, correlationId);
            jobAuditService.success(audit, "Batch launch dispatched to Batch Service. correlationId=" + correlationId);
        } catch (Exception ex) {
            jobAuditService.failed(audit, "Failed to dispatch batch launch to Batch Service: " + ex.getMessage());
            throw new JobExecutionException("Batch Service unreachable", ex);
        }
    }
}
