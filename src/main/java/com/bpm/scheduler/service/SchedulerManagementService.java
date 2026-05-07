package com.bpm.scheduler.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.quartz.JobDataMap;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerKey;
import org.springframework.stereotype.Service;

@Service
public class SchedulerManagementService {

    private final Scheduler scheduler;

    public SchedulerManagementService(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    public List<Map<String, Object>> listJobs() throws SchedulerException {
        List<Map<String, Object>> jobs = new ArrayList<>();
        Set<JobKey> jobKeys = scheduler.getJobKeys(org.quartz.impl.matchers.GroupMatcher.jobGroupEquals(SchedulerJobCatalog.GROUP));
        for (JobKey jobKey : jobKeys) {
            Map<String, Object> job = new HashMap<>();
            job.put("name", jobKey.getName());
            job.put("group", jobKey.getGroup());
            List<? extends Trigger> triggers = scheduler.getTriggersOfJob(jobKey);
            List<Map<String, Object>> triggerData = new ArrayList<>();
            for (Trigger trigger : triggers) {
                Map<String, Object> triggerMap = new HashMap<>();
                TriggerKey triggerKey = trigger.getKey();
                triggerMap.put("name", triggerKey.getName());
                triggerMap.put("type", trigger.getClass().getSimpleName());
                triggerMap.put("state", scheduler.getTriggerState(triggerKey).name());
                triggerMap.put("nextFireTime", trigger.getNextFireTime());
                triggerMap.put("previousFireTime", trigger.getPreviousFireTime());
                triggerData.add(triggerMap);
            }
            job.put("triggers", triggerData);
            jobs.add(job);
        }
        return jobs;
    }

    public void triggerNow(String jobName, Map<String, Object> payload) throws SchedulerException {
        JobKey key = new JobKey(jobName, SchedulerJobCatalog.GROUP);
        JobDataMap dataMap = new JobDataMap();
        if (payload != null) {
            dataMap.putAll(payload);
        }
        scheduler.triggerJob(key, dataMap);
    }

    public void pauseJob(String jobName) throws SchedulerException {
        scheduler.pauseJob(new JobKey(jobName, SchedulerJobCatalog.GROUP));
    }

    public void resumeJob(String jobName) throws SchedulerException {
        scheduler.resumeJob(new JobKey(jobName, SchedulerJobCatalog.GROUP));
    }
}
