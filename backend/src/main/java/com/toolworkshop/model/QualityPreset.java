package com.toolworkshop.model;

public enum QualityPreset {
    FAST("veryfast", 28, 36),
    MEDIUM("fast", 23, 32),
    HIGH("slow", 18, 28);

    private final String ffmpegPreset;
    private final int crf;
    private final int crfWebm;

    QualityPreset(String ffmpegPreset, int crf, int crfWebm) {
        this.ffmpegPreset = ffmpegPreset;
        this.crf = crf;
        this.crfWebm = crfWebm;
    }

    public String ffmpegPreset() {
        return ffmpegPreset;
    }

    public int crf() {
        return crf;
    }

    public int crfWebm() {
        return crfWebm;
    }

    public static QualityPreset fromStringOrDefault(String raw) {
        if (raw == null || raw.isBlank()) {
            return MEDIUM;
        }
        for (QualityPreset value : values()) {
            if (value.name().equalsIgnoreCase(raw.trim())) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unsupported quality: " + raw);
    }
}
