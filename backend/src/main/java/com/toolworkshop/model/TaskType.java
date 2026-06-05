package com.toolworkshop.model;

import java.util.List;

public enum TaskType {
    DOC_TO_PDF(List.of(".doc", ".docx"), 1, 1, JobResultMode.SINGLE_FILE),
    PDF_TO_DOCX(List.of(".pdf"), 1, 1, JobResultMode.SINGLE_FILE),
    VIDEO_CONVERT(List.of(".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv"), 1, 1, JobResultMode.SINGLE_FILE),
    IMAGE_RESIZE(List.of(".jpg", ".jpeg", ".png"), 1, 100, JobResultMode.ZIP),
    IMAGES_TO_PDF(List.of(".jpg", ".jpeg", ".png"), 1, 100, JobResultMode.SINGLE_FILE),
    PDF_TO_IMAGES(List.of(".pdf"), 1, 20, JobResultMode.ZIP),
    VIDEO_REVERSE(List.of(".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv"), 1, 20, JobResultMode.ZIP),
    AUDIO_SPEED(List.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"), 1, 100, JobResultMode.ZIP),
    AUDIO_MERGE(List.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"), 2, 100, JobResultMode.SINGLE_FILE),
    AUDIO_CUT(List.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"), 1, 100, JobResultMode.ZIP);

    private final List<String> allowedInputExtensions;
    private final int minFiles;
    private final int maxFiles;
    private final JobResultMode resultMode;

    TaskType(List<String> allowedInputExtensions, int minFiles, int maxFiles, JobResultMode resultMode) {
        this.allowedInputExtensions = allowedInputExtensions;
        this.minFiles = minFiles;
        this.maxFiles = maxFiles;
        this.resultMode = resultMode;
    }

    public List<String> allowedInputExtensions() {
        return allowedInputExtensions;
    }

    public int minFiles() {
        return minFiles;
    }

    public int maxFiles() {
        return maxFiles;
    }

    public JobResultMode defaultResultMode() {
        return resultMode;
    }

    public JobResultMode resultMode() {
        return defaultResultMode();
    }

    public static TaskType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("task is required");
        }
        for (TaskType value : values()) {
            if (value.name().equalsIgnoreCase(raw.trim())) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unsupported task: " + raw);
    }
}
