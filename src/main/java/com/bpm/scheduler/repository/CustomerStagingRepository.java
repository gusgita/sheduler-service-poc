package com.bpm.scheduler.repository;

import com.bpm.scheduler.domain.CustomerStaging;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface CustomerStagingRepository extends JpaRepository<CustomerStaging, Long> {

    Page<CustomerStaging> findByClaimTokenOrderByIdAsc(String claimToken, Pageable pageable);

    @Query("SELECT MIN(cs.id), MAX(cs.id) FROM CustomerStaging cs WHERE cs.status = 'NEW'")
    List<Object[]> findPendingMinMaxId();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query(value = """
        UPDATE customer_staging
        SET status = 'CLAIMED',
            claim_token = :claimToken,
            claimed_at = CURRENT_TIMESTAMP,
            error_message = NULL
        WHERE status = 'NEW'
          AND id BETWEEN :minId AND :maxId
        """, nativeQuery = true)
    int claimRange(@Param("claimToken") String claimToken, @Param("minId") long minId, @Param("maxId") long maxId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query(value = """
        UPDATE customer_staging cs
        JOIN (
            SELECT id FROM (
                SELECT id,
                       status,
                       ROW_NUMBER() OVER (PARTITION BY external_id ORDER BY id) AS row_num
                FROM customer_staging WHERE status IN ('DONE', 'NEW')
            ) ranked
            WHERE ranked.row_num > 1 and ranked.status = 'NEW'
        ) duplicates ON duplicates.id = cs.id
        SET cs.status = 'DUPLICATE',
            cs.claim_token = NULL,
            cs.claimed_at = NULL,
            cs.error_message = 'Duplicate external_id in staging import'
        """, nativeQuery = true)
    int markDuplicatesByExternalId();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query(value = """
        UPDATE customer_staging
        SET status = 'NEW',
            processed = 0,
            claim_token = NULL,
            claimed_at = NULL,
            error_message = NULL
        WHERE status = 'FAILED'
        """, nativeQuery = true)
    int retryFailedRows();

    long countByProcessedFalse();
}
