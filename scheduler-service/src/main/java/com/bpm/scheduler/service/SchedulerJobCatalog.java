package com.bpm.scheduler.service;

public final class SchedulerJobCatalog {

    private SchedulerJobCatalog() {
    }

    public static final String GROUP = "POC";

    public static final String HEARTBEAT_JOB = "heartbeatJob";
    public static final String DAILY_REPORT_JOB = "dailyReportJob";
    public static final String RETENTION_CLEANUP_JOB = "retentionCleanupJob";
    public static final String BATCH_LAUNCH_JOB = "batchLaunchJob";
    public static final String DATA_VALIDATION_JOB = "dataValidationJob";
    public static final String CUSTOMER_STAGING_IMPORT_JOB = "customerStagingImportJob";
    public static final String CUSTOMER_STAGING_DEDUPLICATION_JOB = "customerStagingDeduplicationJob";
}
