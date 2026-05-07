package com.bpm.scheduler.quartz;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.service.JobAuditService;
import com.bpm.scheduler.service.SchedulerJobCatalog;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

@Component
@DisallowConcurrentExecution
public class DailyReportQuartzJob implements Job {

    private final JobAuditService jobAuditService;

    public DailyReportQuartzJob(JobAuditService jobAuditService) {
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobDataMap dataMap = context.getMergedJobDataMap();
        String reportType = dataMap.getString("reportType");
        String tenant = dataMap.getString("tenant");

        JobAudit audit = jobAuditService.start(SchedulerJobCatalog.DAILY_REPORT_JOB, context.getTrigger().getKey().toString());
        String message = "Generated report type=" + reportType + ", tenant=" + tenant;
        jobAuditService.success(audit, message);
    }
}
