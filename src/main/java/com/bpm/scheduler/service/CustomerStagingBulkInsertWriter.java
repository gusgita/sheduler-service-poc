package com.bpm.scheduler.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomerStagingBulkInsertWriter {

    private final SimpleJdbcInsert customerStagingInsert;

    public CustomerStagingBulkInsertWriter(DataSource dataSource) {
        this.customerStagingInsert = new SimpleJdbcInsert(dataSource)
            .withTableName("customer_staging")
            .usingColumns(
                "external_id",
                "full_name",
                "email",
                "birthday",
                "username",
                "sex",
                "address",
                "processed",
                "status",
                "claim_token",
                "claimed_at",
                "error_message"
            );
    }

    @Transactional
    public void writeChunk(List<StagingRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }

        @SuppressWarnings("unchecked")
        Map<String, Object>[] batch = rows.stream()
            .map(this::toParameters)
            .toArray(Map[]::new);

        customerStagingInsert.executeBatch(batch);
    }

    private Map<String, Object> toParameters(StagingRow row) {
        Map<String, Object> params = new HashMap<>();
        params.put("external_id", row.externalId());
        params.put("full_name", row.fullName());
        params.put("email", row.email());
        params.put("birthday", row.birthday());
        params.put("username", row.username());
        params.put("sex", row.sex());
        params.put("address", row.address());
        params.put("processed", false);
        params.put("status", "NEW");
        params.put("claim_token", null);
        params.put("claimed_at", null);
        params.put("error_message", null);
        return params;
    }

    public record StagingRow(
        String externalId,
        String fullName,
        String email,
        LocalDate birthday,
        String username,
        String sex,
        String address
    ) {}
}
