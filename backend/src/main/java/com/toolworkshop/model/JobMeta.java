package com.toolworkshop.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JobMeta {
    private String jobId;
    private TaskType taskType;
    private VideoTargetFormat targetFormat;
    private QualityPreset quality;
    private JobStatus status;
    private String message;
    private String token;
    private List<InputFileMeta> inputFiles = new ArrayList<>();
    private Map<String, Object> params = new LinkedHashMap<>();
    private JobResultMode resultMode;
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

    public List<InputFileMeta> getInputFiles() {
        return Collections.unmodifiableList(inputFiles);
    }

    public void setInputFiles(List<InputFileMeta> inputFiles) {
        this.inputFiles = inputFiles == null ? new ArrayList<>() : new ArrayList<>(inputFiles);
    }

    public Map<String, Object> getParams() {
        return Collections.unmodifiableMap(params);
    }

    public void setParams(Map<String, Object> params) {
        this.params = params == null ? new LinkedHashMap<>() : new LinkedHashMap<>(params);
    }

    public JobResultMode getResultMode() {
        return resultMode;
    }

    public void setResultMode(JobResultMode resultMode) {
        this.resultMode = resultMode;
    }

    public String getInputFilename() {
        return inputFiles.isEmpty() ? null : inputFiles.get(0).getOriginalFilename();
    }

    public void setInputFilename(String inputFilename) {
        firstInputFile().setOriginalFilename(inputFilename);
    }

    public String getInputPath() {
        return inputFiles.isEmpty() ? null : inputFiles.get(0).getPath();
    }

    public void setInputPath(String inputPath) {
        firstInputFile().setPath(inputPath);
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

    private InputFileMeta firstInputFile() {
        if (inputFiles.isEmpty()) {
            inputFiles.add(new InputFileMeta());
        }
        return inputFiles.get(0);
    }
}
