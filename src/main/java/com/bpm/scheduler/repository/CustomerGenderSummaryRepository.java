package com.bpm.scheduler.repository;

import com.bpm.scheduler.domain.CustomerGenderSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerGenderSummaryRepository extends JpaRepository<CustomerGenderSummary, Long> {
}
