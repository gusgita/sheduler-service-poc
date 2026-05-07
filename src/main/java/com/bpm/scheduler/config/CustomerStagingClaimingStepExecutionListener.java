package com.bpm.scheduler.config;

import com.bpm.scheduler.repository.CustomerStagingRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerStagingClaimingStepExecutionListener implements StepExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(CustomerStagingClaimingStepExecutionListener.class);

    private final CustomerStagingRepository customerStagingRepository;

    public CustomerStagingClaimingStepExecutionListener(CustomerStagingRepository customerStagingRepository) {
        this.customerStagingRepository = customerStagingRepository;
    }

    @Override
    public void beforeStep(StepExecution stepExecution) {
        long minId = stepExecution.getExecutionContext().getLong("minId", 0L);
        long maxId = stepExecution.getExecutionContext().getLong("maxId", -1L);

        String claimToken = Long.toHexString(stepExecution.getJobExecutionId()) + "-" + UUID.randomUUID().toString().replace("-", "");
        int claimed = 0;
        if (maxId >= minId) {
            claimed = customerStagingRepository.claimRange(claimToken, minId, maxId);
        }

        stepExecution.getExecutionContext().putString("claimToken", claimToken);
        stepExecution.getExecutionContext().putInt("claimedCount", claimed);

        log.info("Claimed {} staging rows for partition [{}-{}] with token={}", claimed, minId, maxId, claimToken);
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        return stepExecution.getExitStatus();
    }
}
