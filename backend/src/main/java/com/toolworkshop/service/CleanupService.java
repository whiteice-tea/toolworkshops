package com.toolworkshop.service;

import com.toolworkshop.model.JobMeta;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Instant;

@Service
public class CleanupService {

    private final JobService jobService;

    public CleanupService(JobService jobService) {
        this.jobService = jobService;
    }

    @Scheduled(fixedDelayString = "#{${app.cleanup-interval-seconds:60} * 1000}")
    public void cleanupExpiredJobs() {
        Instant now = Instant.now();
        for (Path metaPath : jobService.listMetaFiles()) {
            JobMeta meta = jobService.readMetaFromPath(metaPath);
            if (meta == null) {
                jobService.deleteJobByDirectory(metaPath.getParent());
                continue;
            }
            if (jobService.isExpired(meta, now)) {
                if (meta.getJobId() == null || meta.getJobId().isBlank()) {
                    jobService.deleteJobByDirectory(metaPath.getParent());
                } else {
                    jobService.deleteJob(meta.getJobId());
                }
            }
        }
    }
}
