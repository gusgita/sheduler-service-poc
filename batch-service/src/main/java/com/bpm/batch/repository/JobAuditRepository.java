package com.bpm.batch.repository;

import com.bpm.batch.domain.JobAudit;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobAuditRepository extends JpaRepository<JobAudit, Long> {

    void deleteByFinishedAtBefore(Instant finishedAt);
}
