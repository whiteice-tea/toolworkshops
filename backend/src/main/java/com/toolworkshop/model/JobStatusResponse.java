package com.toolworkshop.model;

import java.time.Instant;

public class JobStatusResponse {
    private String jobId;
    private JobStatus status;
    private String message;
    private Instant expiresAt;
    private String downloadUrl;

    public JobStatusResponse() {
    }

    public JobStatusResponse(String jobId, JobStatus status, String message, Instant expiresAt, String downloadUrl) {
        this.jobId = jobId;
        this.status = status;
        this.message = message;
        this.expiresAt = expiresAt;
        this.downloadUrl = downloadUrl;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }
}
