package com.bpm.scheduler.config;

import com.bpm.scheduler.service.SchedulerJobCatalog;
import java.util.UUID;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.JobKey;
import org.quartz.JobListener;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CustomerStagingImportCompletionListener implements JobListener {

    private static final Logger logger = LoggerFactory.getLogger(CustomerStagingImportCompletionListener.class);
    private Scheduler scheduler;

    public CustomerStagingImportCompletionListener(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public String getName() {
        return "CustomerStagingImportCompletionListener";
    }

    @Override
    public void jobToBeExecuted(JobExecutionContext context) {
        // Not used for this implementation
    }

    @Override
    public void jobExecutionVetoed(JobExecutionContext context) {
        // Not used for this implementation
    }

    @Override
    public void jobWasExecuted(JobExecutionContext context, JobExecutionException jobException) {
        // Only proceed if this is the customer staging import job
        JobKey jobKey = context.getJobDetail().getKey();
        if (!jobKey.getName().equals(SchedulerJobCatalog.CUSTOMER_STAGING_IMPORT_JOB)) {
            return;
        }

        // Trigger batch launch job only if the customer staging import job completed successfully
        if (jobException == null) {
            logger.info("Customer staging import job completed successfully. Triggering batch launch job...");
            triggerBatchLaunchJob();
        } else {
            logger.warn("Customer staging import job failed with exception: {}", jobException.getMessage());
        }
    }

    private void triggerBatchLaunchJob() {
        try {
            JobKey batchLaunchJobKey = new JobKey(SchedulerJobCatalog.BATCH_LAUNCH_JOB, SchedulerJobCatalog.GROUP);

            // Create a one-time trigger for immediate execution
            Trigger trigger = TriggerBuilder.newTrigger()
                .forJob(batchLaunchJobKey)
                .withIdentity("batchLaunchImmediate-" + UUID.randomUUID(), SchedulerJobCatalog.GROUP)
                .startNow()
                .build();

            scheduler.scheduleJob(trigger);
            logger.info("Batch launch job has been scheduled for immediate execution");
        } catch (SchedulerException e) {
            logger.error("Failed to trigger batch launch job", e);
        }
    }
}
