package com.bpm.scheduler.quartz;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.service.JobAuditService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.bpm.scheduler.service.SchedulerJobCatalog;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

@Component
@DisallowConcurrentExecution
public class RetentionCleanupQuartzJob implements Job {

    private final JobAuditService jobAuditService;

    public RetentionCleanupQuartzJob(JobAuditService jobAuditService) {
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobDataMap dataMap = context.getMergedJobDataMap();
        int retentionDays = dataMap.containsKey("retentionDays") ? dataMap.getInt("retentionDays") : 7;

        JobAudit audit = jobAuditService.start(SchedulerJobCatalog.RETENTION_CLEANUP_JOB, context.getTrigger().getKey().toString());
        int deleted = jobAuditService.cleanupBefore(Instant.now().minus(retentionDays, ChronoUnit.DAYS));
        jobAuditService.success(audit, "Cleanup finished. Deleted " + deleted + " old audit rows");
    }
}
