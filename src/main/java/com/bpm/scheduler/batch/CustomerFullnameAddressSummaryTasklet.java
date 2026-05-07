package com.bpm.scheduler.batch;

import com.bpm.scheduler.domain.Customer;
import com.bpm.scheduler.domain.CustomerFullnameAddressSummary;
import com.bpm.scheduler.repository.CustomerFullnameAddressSummaryRepository;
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
public class CustomerFullnameAddressSummaryTasklet implements Tasklet {

    private final CustomerRepository customerRepository;
    private final CustomerFullnameAddressSummaryRepository summaryRepository;

    public CustomerFullnameAddressSummaryTasklet(
        CustomerRepository customerRepository,
        CustomerFullnameAddressSummaryRepository summaryRepository
    ) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
    }

    @Override
    @Transactional
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        summaryRepository.deleteAllInBatch();

        List<Customer> customers = customerRepository.findAll();
        List<CustomerFullnameAddressSummary> summaries = new ArrayList<>(customers.size());

        for (Customer customer : customers) {
            CustomerFullnameAddressSummary summary = new CustomerFullnameAddressSummary();
            summary.setExternalId(customer.getExternalId());
            summary.setFullName(customer.getFullName());
            summary.setAddress(customer.getAddress());
            summaries.add(summary);
        }

        summaryRepository.saveAll(summaries);
        return RepeatStatus.FINISHED;
    }
}
