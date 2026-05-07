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
@Table(name = "customer_username_email_summary")
public class CustomerUsernameEmailSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false, length = 100)
    private String externalId;

    @Column(length = 100)
    private String username;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(name = "run_at", nullable = false, updatable = false)
    private Instant runAt;

    @PrePersist
    void onPersist() {
        if (runAt == null) {
            runAt = Instant.now();
        }
    }

    public Long getId() { return id; }

    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Instant getRunAt() { return runAt; }
}
