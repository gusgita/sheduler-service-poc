package com.bpm.scheduler.config;

import com.bpm.scheduler.batch.CustomerUsernameEmailSummaryTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CustomerUsernameEmailSummaryBatchJobConfiguration {

    @Bean
    public Step customerUsernameEmailSummaryStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        CustomerUsernameEmailSummaryTasklet tasklet
    ) {
        return new StepBuilder("customerUsernameEmailSummaryStep", jobRepository)
            .tasklet(tasklet, transactionManager)
            .build();
    }

    @Bean
    public Job customerUsernameEmailSummaryJob(JobRepository jobRepository, Step customerUsernameEmailSummaryStep) {
        return new JobBuilder("customerUsernameEmailSummaryJob", jobRepository)
            .start(customerUsernameEmailSummaryStep)
            .build();
    }
}
