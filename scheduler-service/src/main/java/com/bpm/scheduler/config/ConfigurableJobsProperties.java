package com.bpm.scheduler.config;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.jobs")
public class ConfigurableJobsProperties {

    private Map<String, JobScheduleConfig> schedules;

    public Map<String, JobScheduleConfig> getSchedules() {
        return schedules;
    }

    public void setSchedules(Map<String, JobScheduleConfig> schedules) {
        this.schedules = schedules;
    }
}
