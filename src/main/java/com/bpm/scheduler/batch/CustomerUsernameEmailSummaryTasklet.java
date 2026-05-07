package com.bpm.scheduler.batch;

import com.bpm.scheduler.domain.Customer;
import com.bpm.scheduler.domain.CustomerUsernameEmailSummary;
import com.bpm.scheduler.repository.CustomerRepository;
import com.bpm.scheduler.repository.CustomerUsernameEmailSummaryRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomerUsernameEmailSummaryTasklet implements Tasklet {

    private final CustomerRepository customerRepository;
    private final CustomerUsernameEmailSummaryRepository summaryRepository;

    public CustomerUsernameEmailSummaryTasklet(
        CustomerRepository customerRepository,
        CustomerUsernameEmailSummaryRepository summaryRepository
    ) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
    }

    @Override
    @Transactional
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        summaryRepository.deleteAllInBatch();

        List<Customer> customers = customerRepository.findAll();
        List<CustomerUsernameEmailSummary> summaries = new ArrayList<>(customers.size());

        for (Customer customer : customers) {
            CustomerUsernameEmailSummary summary = new CustomerUsernameEmailSummary();
            summary.setExternalId(customer.getExternalId());
            summary.setUsername(customer.getUsername());
            summary.setEmail(customer.getEmail());
            summaries.add(summary);
        }

        summaryRepository.saveAll(summaries);
        return RepeatStatus.FINISHED;
    }
}
