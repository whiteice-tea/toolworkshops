package com.toolworkshop.model;

public enum TaskType {
    DOC_TO_PDF,
    PDF_TO_DOCX,
    VIDEO_CONVERT;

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
