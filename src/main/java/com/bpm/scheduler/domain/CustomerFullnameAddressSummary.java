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
@Table(name = "customer_fullname_address_summary")
public class CustomerFullnameAddressSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false, length = 100)
    private String externalId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(length = 300)
    private String address;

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

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Instant getRunAt() { return runAt; }
}
