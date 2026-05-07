package com.bpm.scheduler.quartz;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.service.BatchLaunchService;
import com.bpm.scheduler.service.JobAuditService;
import com.bpm.scheduler.service.SchedulerJobCatalog;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.batch.core.JobExecution;
import org.springframework.stereotype.Component;

@Component
@DisallowConcurrentExecution
public class BatchLaunchQuartzJob implements Job {

    private final BatchLaunchService batchLaunchService;
    private final JobAuditService jobAuditService;

    public BatchLaunchQuartzJob(BatchLaunchService batchLaunchService, JobAuditService jobAuditService) {
        this.batchLaunchService = batchLaunchService;
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobAudit audit = jobAuditService.start(SchedulerJobCatalog.BATCH_LAUNCH_JOB, context.getTrigger().getKey().toString());
        try {
            JobExecution execution = batchLaunchService.launchCustomerImport("quartz:" + context.getTrigger().getKey());
            jobAuditService.success(audit, "Batch launched with executionId=" + execution.getId());
        } catch (Exception ex) {
            jobAuditService.failed(audit, "Batch launch failed: " + ex.getMessage());
            throw new JobExecutionException(ex);
        }
    }
}
