package com.bpm.scheduler.repository;

import com.bpm.scheduler.domain.CustomerUsernameEmailSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerUsernameEmailSummaryRepository extends JpaRepository<CustomerUsernameEmailSummary, Long> {
}
