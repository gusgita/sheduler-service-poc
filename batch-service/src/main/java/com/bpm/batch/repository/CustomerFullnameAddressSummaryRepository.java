package com.bpm.batch.repository;

import com.bpm.batch.domain.CustomerFullnameAddressSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerFullnameAddressSummaryRepository extends JpaRepository<CustomerFullnameAddressSummary, Long> {
}
