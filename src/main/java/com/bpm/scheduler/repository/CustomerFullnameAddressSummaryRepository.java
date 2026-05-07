package com.bpm.scheduler.repository;

import com.bpm.scheduler.domain.CustomerFullnameAddressSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerFullnameAddressSummaryRepository extends JpaRepository<CustomerFullnameAddressSummary, Long> {
}
