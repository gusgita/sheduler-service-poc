package com.bpm.scheduler.config;

import java.util.Date;
import java.util.Map;
import org.quartz.CalendarIntervalScheduleBuilder;
import org.quartz.CronScheduleBuilder;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.ObjectAlreadyExistsException;
import org.quartz.Scheduler;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class ConfigurableJobRegistrar implements CommandLineRunner {

    private final Scheduler scheduler;
    private final ConfigurableJobsProperties jobsProperties;

    public ConfigurableJobRegistrar(Scheduler scheduler, ConfigurableJobsProperties jobsProperties) {
        this.scheduler = scheduler;
        this.jobsProperties = jobsProperties;
    }

    @Override
    public void run(String... args) throws Exception {
        if (jobsProperties.getSchedules() == null) {
            return;
        }

        for (Map.Entry<String, JobScheduleConfig> entry : jobsProperties.getSchedules().entrySet()) {
            String jobName = entry.getKey();
            JobScheduleConfig config = entry.getValue();
            
            try {
                registerConfiguredJob(jobName, config);
            } catch (Exception e) {
                throw new RuntimeException("Failed to register job: " + jobName, e);
            }
        }
    }

    private void registerConfiguredJob(String jobName, JobScheduleConfig config) throws Exception {
        Class<? extends Job> jobClass = loadJobClass(config.getJobClass());

        JobDetail detail = JobBuilder.newJob(jobClass)
            .withIdentity(jobName, "CONFIGURED_JOBS")
            .storeDurably()
            .build();

        // Add job data
        if (config.getJobData() != null && !config.getJobData().isEmpty()) {
            config.getJobData().forEach((key, value) -> 
                detail.getJobDataMap().put(key, value)
            );
        }

        Trigger trigger = createTrigger(jobName, detail, config);

        try {
            if (!scheduler.checkExists(detail.getKey())) {
                scheduler.scheduleJob(detail, trigger);
            }
        } catch (ObjectAlreadyExistsException ignored) {
            // Another node won the startup race; this is expected in clustered mode.
        }
    }

    private Trigger createTrigger(String jobName, JobDetail jobDetail, JobScheduleConfig config) {
        TriggerBuilder<Trigger> triggerBuilder = TriggerBuilder.newTrigger()
            .forJob(jobDetail)
            .withIdentity(jobName + "Trigger", "CONFIGURED_JOBS");

        if ("cron".equalsIgnoreCase(config.getTriggerType())) {
            triggerBuilder.withSchedule(CronScheduleBuilder.cronSchedule(config.getCronExpression()));
        } else if ("calendar".equalsIgnoreCase(config.getTriggerType())) {
            // Calendar interval trigger implementation
            triggerBuilder.withSchedule(CalendarIntervalScheduleBuilder.calendarIntervalSchedule()
                .withIntervalInMinutes(1)); // Default 1 minute
        } else {
            // Default: simple trigger
            int interval = config.getIntervalSeconds() != null ? config.getIntervalSeconds() : 60;
            triggerBuilder
                .startAt(new Date(System.currentTimeMillis() + 10_000))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                    .withIntervalInSeconds(interval)
                    .repeatForever()
                    .withMisfireHandlingInstructionNowWithExistingCount());
        }

        return triggerBuilder.build();
    }

    @SuppressWarnings("unchecked")
    private Class<? extends Job> loadJobClass(String className) throws ClassNotFoundException {
        return (Class<? extends Job>) Class.forName(className);
    }
}
