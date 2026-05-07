package com.bpm.batch.repository;

import com.bpm.batch.domain.CustomerUsernameEmailSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerUsernameEmailSummaryRepository extends JpaRepository<CustomerUsernameEmailSummary, Long> {
}
