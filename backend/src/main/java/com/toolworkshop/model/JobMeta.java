package com.toolworkshop.model;

import java.time.Instant;

public class JobMeta {
    private String jobId;
    private TaskType taskType;
    private VideoTargetFormat targetFormat;
    private QualityPreset quality;
    private JobStatus status;
    private String message;
    private String token;
    private String inputFilename;
    private String inputPath;
    private String outputPath;
    private String outputFilename;
    private Instant createdAt;
    private Instant lastAccessAt;
    private Instant expiresAt;

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public TaskType getTaskType() {
        return taskType;
    }

    public void setTaskType(TaskType taskType) {
        this.taskType = taskType;
    }

    public VideoTargetFormat getTargetFormat() {
        return targetFormat;
    }

    public void setTargetFormat(VideoTargetFormat targetFormat) {
        this.targetFormat = targetFormat;
    }

    public QualityPreset getQuality() {
        return quality;
    }

    public void setQuality(QualityPreset quality) {
        this.quality = quality;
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

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getInputFilename() {
        return inputFilename;
    }

    public void setInputFilename(String inputFilename) {
        this.inputFilename = inputFilename;
    }

    public String getInputPath() {
        return inputPath;
    }

    public void setInputPath(String inputPath) {
        this.inputPath = inputPath;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public void setOutputPath(String outputPath) {
        this.outputPath = outputPath;
    }

    public String getOutputFilename() {
        return outputFilename;
    }

    public void setOutputFilename(String outputFilename) {
        this.outputFilename = outputFilename;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastAccessAt() {
        return lastAccessAt;
    }

    public void setLastAccessAt(Instant lastAccessAt) {
        this.lastAccessAt = lastAccessAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
}
