package com.bpm.scheduler.service;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Fire-and-forget REST client that dispatches batch job requests to the Batch Service.
 * The caller is responsible for auditing and handling failures.
 */
@Service
public class BatchServiceClient {

    private static final Logger log = LoggerFactory.getLogger(BatchServiceClient.class);

    private final RestClient restClient;

    public BatchServiceClient(
        RestClient.Builder restClientBuilder,
        @Value("${app.batch-service.base-url:http://batch-service}") String baseUrl
    ) {
        this.restClient = restClientBuilder
            .baseUrl(baseUrl)
            .build();
    }

    /**
     * Dispatch a customer-import batch launch to the Batch Service.
     * Returns immediately after the Batch Service acknowledges with 202.
     *
     * @param source      human-readable source label (e.g. "quartz:triggerKey")
     * @param correlationId unique ID linking this Quartz trigger event to the batch execution
     */
    public String launchCustomerImport(String source, String correlationId) {
        log.info("Dispatching customer-import launch: source={}, correlationId={}", source, correlationId);
        Map<String, String> body = Map.of("source", source, "correlationId", correlationId);
        restClient.post()
            .uri("/api/batch/customer-import/launch")
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .toBodilessEntity();
        log.info("Batch Service acknowledged customer-import launch: correlationId={}", correlationId);
        return correlationId;
    }
}
