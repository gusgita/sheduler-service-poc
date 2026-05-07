package com.bpm.scheduler.batch;

import com.bpm.scheduler.domain.Customer;
import com.bpm.scheduler.domain.CustomerImportItem;
import com.bpm.scheduler.domain.CustomerStaging;
import java.time.LocalDate;
import java.time.Period;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CustomerImportProcessor implements ItemProcessor<CustomerStaging, CustomerImportItem> {

    private final int minimumAge;

    public CustomerImportProcessor(@Value("${app.customer.import.minimum-age:17}") int minimumAge) {
        this.minimumAge = minimumAge;
    }

    @Override
    public CustomerImportItem process(CustomerStaging item) {
        if (item.getEmail() == null || !item.getEmail().contains("@")) {
            item.setErrorMessage("Invalid email");
            return new CustomerImportItem(item, null);
        }

        if (item.getBirthday() == null) {
            item.setErrorMessage("Birthday is required");
            return new CustomerImportItem(item, null);
        }

        int age = Period.between(item.getBirthday(), LocalDate.now()).getYears();
        if (age < minimumAge) {
            item.setErrorMessage("Customer does not meet minimum age");
            return new CustomerImportItem(item, null);
        }

        String normalizedEmail = item.getEmail().toLowerCase();
        Customer customer = new Customer();
        customer.setExternalId(item.getExternalId());
        customer.setFullName(item.getFullName());
        customer.setEmail(normalizedEmail);
        customer.setBirthday(item.getBirthday());
        customer.setUsername(item.getUsername());
        customer.setSex(item.getSex());
        customer.setAddress(item.getAddress());

        item.setErrorMessage(null);
        return new CustomerImportItem(item, customer);
    }
}
