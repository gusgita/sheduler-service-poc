package com.bpm.scheduler.config;

import com.bpm.scheduler.batch.CustomerFullnameAddressSummaryTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CustomerFullnameAddressSummaryBatchJobConfiguration {

    @Bean
    public Step customerFullnameAddressSummaryStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        CustomerFullnameAddressSummaryTasklet tasklet
    ) {
        return new StepBuilder("customerFullnameAddressSummaryStep", jobRepository)
            .tasklet(tasklet, transactionManager)
            .build();
    }

    @Bean
    public Job customerFullnameAddressSummaryJob(JobRepository jobRepository, Step customerFullnameAddressSummaryStep) {
        return new JobBuilder("customerFullnameAddressSummaryJob", jobRepository)
            .start(customerFullnameAddressSummaryStep)
            .build();
    }
}
