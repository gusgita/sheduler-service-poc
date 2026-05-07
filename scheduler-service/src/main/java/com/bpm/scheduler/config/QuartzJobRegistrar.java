package com.bpm.scheduler.config;

import com.bpm.scheduler.quartz.BatchLaunchQuartzJob;
import com.bpm.scheduler.quartz.CustomerStagingImportQuartzJob;
import com.bpm.scheduler.quartz.DailyReportQuartzJob;
import com.bpm.scheduler.quartz.HeartbeatQuartzJob;
import com.bpm.scheduler.quartz.RetentionCleanupQuartzJob;
import com.bpm.scheduler.service.SchedulerJobCatalog;
import java.util.Date;
import org.quartz.CalendarIntervalScheduleBuilder;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.JobListener;
import org.quartz.ObjectAlreadyExistsException;
import org.quartz.Scheduler;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class QuartzJobRegistrar implements CommandLineRunner {

    private final Scheduler scheduler;
    private final JobListener customerStagingCompletionListener;

    public QuartzJobRegistrar(Scheduler scheduler, CustomerStagingImportCompletionListener customerStagingCompletionListener) {
        this.scheduler = scheduler;
        this.customerStagingCompletionListener = customerStagingCompletionListener;
    }

    @Override
    public void run(String... args) throws Exception {
        registerJobListener();
        registerHeartbeatJob();
        registerDailyReportJob();
        registerRetentionCleanupJob();
        registerCustomerStagingImportJob();
        registerBatchLaunchJob();
    }

    private void registerJobListener() throws Exception {
        // Register the listener for CustomerStagingImportQuartzJob
        // The listener will check if it's the correct job in the jobWasExecuted method
        scheduler.getListenerManager().addJobListener(customerStagingCompletionListener);
    }

    private void registerHeartbeatJob() throws Exception {
        JobDetail detail = JobBuilder.newJob(HeartbeatQuartzJob.class)
            .withIdentity(SchedulerJobCatalog.HEARTBEAT_JOB, SchedulerJobCatalog.GROUP)
            .storeDurably()
            .build();

        Trigger trigger = TriggerBuilder.newTrigger()
            .forJob(detail)
            .withIdentity("heartbeatSimpleTrigger", SchedulerJobCatalog.GROUP)
            .startAt(new Date(System.currentTimeMillis() + 10_000))
            .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                .withIntervalInSeconds(60)
                .repeatForever()
                .withMisfireHandlingInstructionNowWithExistingCount())
            .build();

        scheduleIfNotExists(detail, trigger);
    }

    private void registerDailyReportJob() throws Exception {
        JobDetail detail = JobBuilder.newJob(DailyReportQuartzJob.class)
            .withIdentity(SchedulerJobCatalog.DAILY_REPORT_JOB, SchedulerJobCatalog.GROUP)
            .usingJobData("reportType", "SALES")
            .usingJobData("tenant", "GLOBAL")
            .storeDurably()
            .build();

        Trigger trigger = TriggerBuilder.newTrigger()
            .forJob(detail)
            .withIdentity("dailyReportCronTrigger", SchedulerJobCatalog.GROUP)
            .withSchedule(CronScheduleBuilder.cronSchedule("0 */2 * * * ?"))
            .build();

        scheduleIfNotExists(detail, trigger);
    }

    private void registerRetentionCleanupJob() throws Exception {
        JobDetail detail = JobBuilder.newJob(RetentionCleanupQuartzJob.class)
            .withIdentity(SchedulerJobCatalog.RETENTION_CLEANUP_JOB, SchedulerJobCatalog.GROUP)
            .usingJobData("retentionDays", 7)
            .storeDurably()
            .build();

        Trigger trigger = TriggerBuilder.newTrigger()
            .forJob(detail)
            .withIdentity("retentionCalendarIntervalTrigger", SchedulerJobCatalog.GROUP)
            .withSchedule(CalendarIntervalScheduleBuilder.calendarIntervalSchedule()
                .withIntervalInMinutes(5))
            .startNow()
            .build();

        scheduleIfNotExists(detail, trigger);
    }

    private void registerCustomerStagingImportJob() throws Exception {
        JobDetail detail = JobBuilder.newJob(CustomerStagingImportQuartzJob.class)
            .withIdentity(SchedulerJobCatalog.CUSTOMER_STAGING_IMPORT_JOB, SchedulerJobCatalog.GROUP)
            .storeDurably()
            .build();

        Trigger trigger = TriggerBuilder.newTrigger()
            .forJob(detail)
            .withIdentity("customerStagingImportCronTrigger", SchedulerJobCatalog.GROUP)
            .withSchedule(CronScheduleBuilder.cronSchedule("0 */2 * * * ?"))
            .build();

        scheduleIfNotExists(detail, trigger);
    }

    private void registerBatchLaunchJob() throws Exception {
        JobDetail detail = JobBuilder.newJob(BatchLaunchQuartzJob.class)
            .withIdentity(SchedulerJobCatalog.BATCH_LAUNCH_JOB, SchedulerJobCatalog.GROUP)
            .storeDurably()
            .build();

        try {
            if (!scheduler.checkExists(new JobKey(SchedulerJobCatalog.BATCH_LAUNCH_JOB, SchedulerJobCatalog.GROUP))) {
                scheduler.addJob(detail, true);
            }
        } catch (ObjectAlreadyExistsException ignored) {
            // Another node won the startup race; this is expected in clustered mode.
        }
    }

    private void scheduleIfNotExists(JobDetail jobDetail, Trigger trigger) throws Exception {
        try {
            if (!scheduler.checkExists(jobDetail.getKey())) {
                scheduler.scheduleJob(jobDetail, trigger);
                return;
            }

            if (!scheduler.checkExists(trigger.getKey())) {
                scheduler.scheduleJob(trigger);
            }
        } catch (ObjectAlreadyExistsException ignored) {
            // Another node won the startup race; this is expected in clustered mode.
        }
    }
}
