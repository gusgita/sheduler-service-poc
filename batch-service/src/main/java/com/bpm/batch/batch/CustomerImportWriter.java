package com.bpm.batch.batch;

import com.bpm.batch.domain.Customer;
import com.bpm.batch.domain.CustomerImportItem;
import com.bpm.batch.domain.CustomerStaging;
import com.bpm.batch.repository.CustomerRepository;
import com.bpm.batch.repository.CustomerStagingRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomerImportWriter implements ItemWriter<CustomerImportItem> {

    private final CustomerRepository customerRepository;
    private final CustomerStagingRepository customerStagingRepository;

    public CustomerImportWriter(CustomerRepository customerRepository, CustomerStagingRepository customerStagingRepository) {
        this.customerRepository = customerRepository;
        this.customerStagingRepository = customerStagingRepository;
    }

    @Override
    @Transactional
    public void write(Chunk<? extends CustomerImportItem> chunk) {
        List<String> externalIds = new ArrayList<>();

        for (CustomerImportItem item : chunk) {
            if (item.customer() == null) {
                continue;
            }
            externalIds.add(item.customer().getExternalId());
        }

        HashSet<String> existingExternalIds = new HashSet<>(customerRepository.findExternalIdByExternalIdIn(externalIds));

        List<Customer> customersToSave = new ArrayList<>();
        List<CustomerStaging> stagingToUpdate = new ArrayList<>();

        for (CustomerImportItem item : chunk) {
            if (item.customer() != null) {
                if (!existingExternalIds.contains(item.customer().getExternalId())) {
                    item.customer().setCustomerStagingId(item.staging().getId());
                    customersToSave.add(item.customer());
                }
            }

            CustomerStaging staging = item.staging();
            staging.setProcessed(true);
            boolean success = item.customer() != null && staging.getErrorMessage() == null;
            staging.setStatus(success ? CustomerStaging.STATUS_DONE : CustomerStaging.STATUS_FAILED);
            staging.setClaimToken(null);
            staging.setClaimedAt(null);
            stagingToUpdate.add(staging);
        }

        if (!customersToSave.isEmpty()) {
            customerRepository.saveAll(customersToSave);
        }
        customerStagingRepository.saveAll(stagingToUpdate);
    }
}
