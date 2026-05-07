package com.bpm.scheduler.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customer_gender_summary")
public class CustomerGenderSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1)
    private String sex;

    @Column(nullable = false)
    private Long cnt;

    @Column(name = "run_at", nullable = false, updatable = false)
    private Instant runAt;

    @PrePersist
    void onPersist() {
        if (runAt == null) {
            runAt = Instant.now();
        }
    }

    public Long getId() { return id; }

    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }

    public Long getCnt() { return cnt; }
    public void setCnt(Long cnt) { this.cnt = cnt; }

    public Instant getRunAt() { return runAt; }
}
