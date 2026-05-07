package com.bpm.scheduler.repository;

import com.bpm.scheduler.domain.JobAudit;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobAuditRepository extends JpaRepository<JobAudit, Long> {

    void deleteByFinishedAtBefore(Instant finishedAt);
}
