package com.bpm.scheduler.batch;

import com.bpm.scheduler.domain.CustomerGenderSummary;
import com.bpm.scheduler.repository.CustomerGenderSummaryRepository;
import com.bpm.scheduler.repository.CustomerRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomerGenderSummaryTasklet implements Tasklet {

    private final CustomerRepository customerRepository;
    private final CustomerGenderSummaryRepository summaryRepository;

    public CustomerGenderSummaryTasklet(
        CustomerRepository customerRepository,
        CustomerGenderSummaryRepository summaryRepository
    ) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
    }

    @Override
    @Transactional
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        summaryRepository.deleteAllInBatch();

        List<Object[]> results = customerRepository.countBySexGrouped();
        List<CustomerGenderSummary> summaries = new ArrayList<>(results.size());

        for (Object[] row : results) {
            String sex = (String) row[0];
            Long count = (Long) row[1];

            CustomerGenderSummary summary = new CustomerGenderSummary();
            summary.setSex(sex);
            summary.setCnt(count);
            summaries.add(summary);
        }

        summaryRepository.saveAll(summaries);
        return RepeatStatus.FINISHED;
    }
}
