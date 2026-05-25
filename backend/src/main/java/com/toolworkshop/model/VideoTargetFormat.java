package com.toolworkshop.model;

public enum VideoTargetFormat {
    MP4("mp4"),
    M4V("m4v"),
    MKV("mkv"),
    MOV("mov"),
    AVI("avi"),
    WEBM("webm"),
    MP3("mp3"),
    WAV("wav");

    private final String extension;

    VideoTargetFormat(String extension) {
        this.extension = extension;
    }

    public String extension() {
        return extension;
    }

    public boolean isAudioOnly() {
        return this == MP3 || this == WAV;
    }

    public static VideoTargetFormat fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("targetFormat is required for VIDEO_CONVERT");
        }
        for (VideoTargetFormat value : values()) {
            if (value.name().equalsIgnoreCase(raw.trim()) || value.extension.equalsIgnoreCase(raw.trim())) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unsupported targetFormat: " + raw);
    }
}
