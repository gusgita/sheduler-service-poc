package com.bpm.batch.config;

import com.bpm.batch.batch.CustomerStagingDeduplicationTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CustomerStagingDeduplicationBatchJobConfiguration {

    private static final String CUSTOMER_STAGING_DEDUPLICATION_JOB = "customerStagingDeduplicationJob";

    @Bean
    public Step customerStagingDeduplicationStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        CustomerStagingDeduplicationTasklet deduplicationTasklet
    ) {
        return new StepBuilder("customerStagingDeduplicationStep", jobRepository)
            .tasklet(deduplicationTasklet, transactionManager)
            .build();
    }

    @Bean
    public Job customerStagingDeduplicationJob(
        JobRepository jobRepository,
        Step customerStagingDeduplicationStep
    ) {
        return new JobBuilder(CUSTOMER_STAGING_DEDUPLICATION_JOB, jobRepository)
            .start(customerStagingDeduplicationStep)
            .build();
    }
}
