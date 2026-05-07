package com.bpm.scheduler.service;

import com.bpm.scheduler.domain.JobAudit;
import com.bpm.scheduler.repository.JobAuditRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobAuditService {

    private final JobAuditRepository jobAuditRepository;

    public JobAuditService(JobAuditRepository jobAuditRepository) {
        this.jobAuditRepository = jobAuditRepository;
    }

    @Transactional
    public JobAudit start(String jobName, String triggeredBy) {
        JobAudit audit = new JobAudit();
        audit.setJobName(jobName);
        audit.setTriggeredBy(triggeredBy);
        audit.setStatus("STARTED");
        audit.setStartedAt(Instant.now());
        return jobAuditRepository.save(audit);
    }

    @Transactional
    public void success(JobAudit audit, String message) {
        audit.setStatus("SUCCESS");
        audit.setMessage(message);
        audit.setFinishedAt(Instant.now());
        jobAuditRepository.save(audit);
    }

    @Transactional
    public void failed(JobAudit audit, String message) {
        audit.setStatus("FAILED");
        audit.setMessage(message);
        audit.setFinishedAt(Instant.now());
        jobAuditRepository.save(audit);
    }

    @Transactional
    public int cleanupBefore(Instant cutoff) {
        long beforeCount = jobAuditRepository.count();
        jobAuditRepository.deleteByFinishedAtBefore(cutoff);
        return (int) (beforeCount - jobAuditRepository.count());
    }
}
