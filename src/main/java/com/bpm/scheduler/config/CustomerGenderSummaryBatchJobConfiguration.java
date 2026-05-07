package com.bpm.scheduler.config;

import com.bpm.scheduler.batch.CustomerGenderSummaryTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CustomerGenderSummaryBatchJobConfiguration {

    @Bean
    public Step customerGenderSummaryStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        CustomerGenderSummaryTasklet tasklet
    ) {
        return new StepBuilder("customerGenderSummaryStep", jobRepository)
            .tasklet(tasklet, transactionManager)
            .build();
    }

    @Bean
    public Job customerGenderSummaryJob(JobRepository jobRepository, Step customerGenderSummaryStep) {
        return new JobBuilder("customerGenderSummaryJob", jobRepository)
            .start(customerGenderSummaryStep)
            .build();
    }
}
