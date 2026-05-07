package com.bpm.scheduler.batch;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.repository.CustomerRepository;
import com.bpm.scheduler.repository.CustomerStagingRepository;
import com.bpm.scheduler.service.JobAuditService;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

@Component
public class CustomerImportSummaryTasklet implements Tasklet {

    private final CustomerRepository customerRepository;
    private final CustomerStagingRepository customerStagingRepository;
    private final JobAuditService jobAuditService;

    public CustomerImportSummaryTasklet(
        CustomerRepository customerRepository,
        CustomerStagingRepository customerStagingRepository,
        JobAuditService jobAuditService
    ) {
        this.customerRepository = customerRepository;
        this.customerStagingRepository = customerStagingRepository;
        this.jobAuditService = jobAuditService;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        long importedCount = customerRepository.count();
        long pendingCount = customerStagingRepository.countByProcessedFalse();

        JobAudit audit = jobAuditService.start("customerImportSummary", "batch-tasklet");
        jobAuditService.success(audit, "Imported customers=" + importedCount + ", pending staging=" + pendingCount);

        return RepeatStatus.FINISHED;
    }
}
