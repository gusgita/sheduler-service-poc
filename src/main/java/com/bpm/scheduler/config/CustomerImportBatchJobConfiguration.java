package com.bpm.scheduler.config;

import com.bpm.scheduler.domain.CustomerImportItem;
import com.bpm.scheduler.batch.CustomerImportProcessor;
import com.bpm.scheduler.batch.CustomerImportSummaryTasklet;
import com.bpm.scheduler.batch.CustomerImportWriter;
import com.bpm.scheduler.domain.CustomerStaging;
import com.bpm.scheduler.repository.CustomerStagingRepository;
import java.util.Map;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemReader;
import org.springframework.batch.item.data.builder.RepositoryItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CustomerImportBatchJobConfiguration {

    @Bean
    @StepScope
    public RepositoryItemReader<CustomerStaging> customerStagingReader(
        CustomerStagingRepository repository,
        @Value("#{stepExecutionContext['claimToken']}") String claimToken
    ) {
        return new RepositoryItemReaderBuilder<CustomerStaging>()
            .name("customerStagingReader")
            .repository(repository)
            .methodName("findByClaimTokenOrderByIdAsc")
            .arguments(claimToken)
            .pageSize(200)
            .sorts(Map.of("id", org.springframework.data.domain.Sort.Direction.ASC))
            .build();
    }

    @Bean
    public Step customerImportWorkerStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        RepositoryItemReader<CustomerStaging> customerStagingReader,
        CustomerImportProcessor customerImportProcessor,
        CustomerImportWriter customerImportWriter,
        CustomerStagingClaimingStepExecutionListener claimingListener
    ) {
        return new StepBuilder("customerImportWorkerStep", jobRepository)
            .<CustomerStaging, CustomerImportItem>chunk(200, transactionManager)
            .reader(customerStagingReader)
            .processor(customerImportProcessor)
            .writer(customerImportWriter)
            .listener(claimingListener)
            .build();
    }

    @Bean
    public TaskExecutor customerImportTaskExecutor(
        @Value("${app.customer.import.partition.core-pool-size:4}") int corePoolSize,
        @Value("${app.customer.import.partition.max-pool-size:8}") int maxPoolSize,
        @Value("${app.customer.import.partition.queue-capacity:16}") int queueCapacity
    ) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("customer-import-");
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.initialize();
        return executor;
    }

    @Bean
    public Step customerImportStep(
        JobRepository jobRepository,
        Step customerImportWorkerStep,
        CustomerStagingRangePartitioner customerStagingRangePartitioner,
        TaskExecutor customerImportTaskExecutor,
        @Value("${app.customer.import.partition.grid-size:8}") int gridSize
    ) {
        return new StepBuilder("customerImportStep", jobRepository)
            .partitioner("customerImportWorkerStep", customerStagingRangePartitioner)
            .step(customerImportWorkerStep)
            .taskExecutor(customerImportTaskExecutor)
            .gridSize(gridSize)
            .build();
    }

    @Bean
    public Step customerImportSummaryStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        CustomerImportSummaryTasklet summaryTasklet
    ) {
        return new StepBuilder("customerImportSummaryStep", jobRepository)
            .tasklet(summaryTasklet, transactionManager)
            .build();
    }

    @Bean
    public Job customerImportJob(JobRepository jobRepository, Step customerImportStep, Step customerImportSummaryStep) {
        return new JobBuilder("customerImportJob", jobRepository)
            .start(customerImportStep)
            .next(customerImportSummaryStep)
            .build();
    }
}
