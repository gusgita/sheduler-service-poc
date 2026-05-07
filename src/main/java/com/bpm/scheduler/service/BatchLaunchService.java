package com.bpm.scheduler.service;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class BatchLaunchService {

    private static final ExecutorService PARALLEL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private final JobLauncher jobLauncher;
    private final Job customerStagingDeduplicationJob;
    private final Job customerImportJob;
    private final Job customerUsernameEmailSummaryJob;
    private final Job customerGenderSummaryJob;
    private final Job customerFullnameAddressSummaryJob;

    public BatchLaunchService(
        JobLauncher jobLauncher,
        @Qualifier("customerStagingDeduplicationJob") Job customerStagingDeduplicationJob,
        @Qualifier("customerImportJob") Job customerImportJob,
        @Qualifier("customerUsernameEmailSummaryJob") Job customerUsernameEmailSummaryJob,
        @Qualifier("customerGenderSummaryJob") Job customerGenderSummaryJob,
        @Qualifier("customerFullnameAddressSummaryJob") Job customerFullnameAddressSummaryJob
    ) {
        this.jobLauncher = jobLauncher;
        this.customerStagingDeduplicationJob = customerStagingDeduplicationJob;
        this.customerImportJob = customerImportJob;
        this.customerUsernameEmailSummaryJob = customerUsernameEmailSummaryJob;
        this.customerGenderSummaryJob = customerGenderSummaryJob;
        this.customerFullnameAddressSummaryJob = customerFullnameAddressSummaryJob;
    }

    public JobExecution launchCustomerImport(String source) throws Exception {
        JobParameters parameters = new JobParametersBuilder()
            .addString("source", source)
            .addLong("epochMillis", Instant.now().toEpochMilli())
            .toJobParameters();

        JobExecution dedupExecution = jobLauncher.run(customerStagingDeduplicationJob, parameters);
        if (dedupExecution.getStatus() != BatchStatus.COMPLETED) {
            throw new IllegalStateException(
                "customerStagingDeduplicationJob failed with status=" + dedupExecution.getStatus());
        }

        JobExecution importExecution = jobLauncher.run(customerImportJob, parameters);
        if (importExecution.getStatus() != BatchStatus.COMPLETED) {
            throw new IllegalStateException(
                "customerImportJob failed with status=" + importExecution.getStatus());
        }

        launchSummaryJobsInParallel(parameters);

        return importExecution;
    }

    private void launchSummaryJobsInParallel(JobParameters baseParams) throws Exception {
        long ts = Instant.now().toEpochMilli();

        CompletableFuture<Void> futureA = CompletableFuture.runAsync(
            () -> launchSilently(customerUsernameEmailSummaryJob, baseParams, "usernameEmail", ts),
            PARALLEL_EXECUTOR
        );
        CompletableFuture<Void> futureB = CompletableFuture.runAsync(
            () -> launchSilently(customerGenderSummaryJob, baseParams, "genderSummary", ts),
            PARALLEL_EXECUTOR
        );
        CompletableFuture<Void> futureC = CompletableFuture.runAsync(
            () -> launchSilently(customerFullnameAddressSummaryJob, baseParams, "fullnameAddress", ts),
            PARALLEL_EXECUTOR
        );

        CompletableFuture.allOf(futureA, futureB, futureC).join();
    }

    private void launchSilently(Job job, JobParameters baseParams, String qualifier, long ts) {
        try {
            JobParameters params = new JobParametersBuilder(baseParams)
                .addString("summaryType", qualifier)
                .addLong("summaryTs", ts)
                .toJobParameters();
            JobExecution execution = jobLauncher.run(job, params);
            if (execution.getStatus() != BatchStatus.COMPLETED) {
                throw new IllegalStateException(
                    job.getName() + " failed with status=" + execution.getStatus());
            }
        } catch (Exception ex) {
            throw new RuntimeException("Summary job [" + job.getName() + "] failed: " + ex.getMessage(), ex);
        }
    }
}
