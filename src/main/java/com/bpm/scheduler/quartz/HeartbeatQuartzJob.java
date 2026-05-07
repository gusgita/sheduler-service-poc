package com.bpm.scheduler.quartz;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.service.JobAuditService;
import com.bpm.scheduler.service.SchedulerJobCatalog;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

@Component
@DisallowConcurrentExecution
public class HeartbeatQuartzJob implements Job {

    private final JobAuditService jobAuditService;

    public HeartbeatQuartzJob(JobAuditService jobAuditService) {
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobAudit audit = jobAuditService.start(SchedulerJobCatalog.HEARTBEAT_JOB, context.getTrigger().getKey().toString());
        jobAuditService.success(audit, "Heartbeat executed at " + context.getFireTime());
    }
}
