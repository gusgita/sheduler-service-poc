package com.bpm.batch.repository;

import com.bpm.batch.domain.CustomerGenderSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerGenderSummaryRepository extends JpaRepository<CustomerGenderSummary, Long> {
}
