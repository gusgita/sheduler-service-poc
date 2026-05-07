package com.bpm.scheduler.batch;

import com.bpm.scheduler.repository.CustomerStagingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

@Component
public class CustomerStagingDeduplicationTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(CustomerStagingDeduplicationTasklet.class);

    private final CustomerStagingRepository customerStagingRepository;

    public CustomerStagingDeduplicationTasklet(CustomerStagingRepository customerStagingRepository) {
        this.customerStagingRepository = customerStagingRepository;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        int duplicatesMarked = customerStagingRepository.markDuplicatesByExternalId();
        log.info("Customer staging deduplication completed. Marked {} duplicate rows", duplicatesMarked);
        return RepeatStatus.FINISHED;
    }
}
