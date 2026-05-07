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
public class DataValidationQuartzJob implements Job {

    private final JobAuditService jobAuditService;

    public DataValidationQuartzJob(JobAuditService jobAuditService) {
        this.jobAuditService = jobAuditService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        String validationType = context.getJobDetail().getJobDataMap().getString("validationType");
        
        JobAudit audit = jobAuditService.start(SchedulerJobCatalog.DATA_VALIDATION_JOB, context.getTrigger().getKey().toString());
        
        try {
            // Validate customer data
            int validatedRecords = validateCustomerData(validationType);
            jobAuditService.success(audit, String.format("Data validation completed. Type: %s, Records validated: %d", validationType, validatedRecords));
        } catch (Exception e) {
            jobAuditService.failed(audit, "Data validation failed: " + e.getMessage());
            throw new JobExecutionException("Data validation failed", e);
        }
    }

    private int validateCustomerData(String validationType) {
        // Placeholder for actual validation logic
        return 0;
    }
}
