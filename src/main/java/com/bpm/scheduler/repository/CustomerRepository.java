package com.bpm.scheduler.repository;

import com.bpm.scheduler.domain.Customer;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("SELECT c.externalId FROM Customer c WHERE c.externalId IN :externalIds")
    List<String> findExternalIdByExternalIdIn(Collection<String> externalIds);

    @Query("SELECT c.sex, COUNT(c) FROM Customer c WHERE c.sex IS NOT NULL GROUP BY c.sex")
    List<Object[]> countBySexGrouped();
}
