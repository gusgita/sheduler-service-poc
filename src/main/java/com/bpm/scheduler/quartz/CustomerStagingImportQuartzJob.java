package com.bpm.scheduler.quartz;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.service.CustomerStagingFtpImportService;
import com.bpm.scheduler.service.JobAuditService;
import com.bpm.scheduler.service.SchedulerJobCatalog;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

@Component
@DisallowConcurrentExecution
public class CustomerStagingImportQuartzJob implements Job {

    private final CustomerStagingFtpImportService ftpImportService;
    private final JobAuditService jobAuditService;

    public CustomerStagingImportQuartzJob(
        CustomerStagingFtpImportService ftpImportService,
        JobAuditService jobAuditService
    ) {
        this.ftpImportService = ftpImportService;
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobAudit audit = jobAuditService.start(
                SchedulerJobCatalog.CUSTOMER_STAGING_IMPORT_JOB,
            context.getTrigger().getKey().toString()
        );
        try {
            ftpImportService.importFromFtp();
            jobAuditService.success(audit, "Customer staging FTP import completed successfully");
        } catch (Exception ex) {
            jobAuditService.failed(audit, "Customer staging FTP import failed: " + ex.getMessage());
            throw new JobExecutionException(ex);
        }
    }
}
