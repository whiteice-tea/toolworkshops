package com.toolworkshop.model;

public class CreateJobResponse {
    private String jobId;
    private JobStatus status;
    private long expiresInSeconds;

    public CreateJobResponse() {
    }

    public CreateJobResponse(String jobId, JobStatus status, long expiresInSeconds) {
        this.jobId = jobId;
        this.status = status;
        this.expiresInSeconds = expiresInSeconds;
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

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public void setExpiresInSeconds(long expiresInSeconds) {
        this.expiresInSeconds = expiresInSeconds;
    }
}
