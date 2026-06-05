package com.toolworkshop.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ToolParams {
    private static final Set<String> IMAGE_FORMATS = Set.of("jpg", "png");
    private static final Set<String> PDF_TO_IMAGES_FORMATS = Set.of("png");
    private static final Set<String> VIDEO_FORMATS = Set.of("mp4", "m4v", "mkv", "mov", "avi", "webm");
    private static final Set<String> AUDIO_FORMATS = Set.of("mp3", "wav");
    private static final Set<String> PAGE_SIZES = Set.of("A4", "LETTER");
    private static final Set<String> ORIENTATIONS = Set.of("portrait", "landscape");

    private Integer width;
    private Integer height;
    private boolean keepRatio = true;
    private String outputFormat;
    private Integer quality = 82;
    private String pageSize = "A4";
    private String orientation = "portrait";
    private Integer marginMm = 10;
    private List<Integer> order = List.of();
    private Integer dpi = 144;
    private Double speed = 1.0;
    private Double startSeconds;
    private Double endSeconds;
    private boolean keepAudio = false;

    public static ToolParams fromJson(ObjectMapper objectMapper, TaskType taskType, String json) throws IOException {
        if (objectMapper == null) {
            throw new IllegalArgumentException("objectMapper is required");
        }
        if (taskType == null) {
            throw new IllegalArgumentException("taskType is required");
        }

        Map<String, Object> values;
        try {
            values = json == null || json.isBlank()
                ? Map.of()
                : objectMapper.readValue(json, new TypeReference<>() {
                });
        } catch (IOException e) {
            throw new IllegalArgumentException("params must be valid JSON", e);
        }

        ToolParams params = new ToolParams();
        params.apply(values, taskType);
        params.applyTaskDefaults(taskType);
        params.validate(taskType);
        return params;
    }

    public Map<String, Object> asMap() {
        Map<String, Object> values = new LinkedHashMap<>();
        putIfPresent(values, "width", width);
        putIfPresent(values, "height", height);
        values.put("keepRatio", keepRatio);
        putIfPresent(values, "outputFormat", outputFormat);
        putIfPresent(values, "quality", quality);
        putIfPresent(values, "pageSize", pageSize);
        putIfPresent(values, "orientation", orientation);
        putIfPresent(values, "marginMm", marginMm);
        if (order != null && !order.isEmpty()) {
            values.put("order", order);
        }
        putIfPresent(values, "dpi", dpi);
        putIfPresent(values, "speed", speed);
        putIfPresent(values, "startSeconds", startSeconds);
        putIfPresent(values, "endSeconds", endSeconds);
        values.put("keepAudio", keepAudio);
        return values;
    }

    public Integer getWidth() {
        return width;
    }

    public Integer getHeight() {
        return height;
    }

    public boolean isKeepRatio() {
        return keepRatio;
    }

    public String getOutputFormat() {
        return outputFormat;
    }

    public Integer getQuality() {
        return quality;
    }

    public String getPageSize() {
        return pageSize;
    }

    public String getOrientation() {
        return orientation;
    }

    public Integer getMarginMm() {
        return marginMm;
    }

    public List<Integer> getOrder() {
        return order;
    }

    public Integer getDpi() {
        return dpi;
    }

    public Double getSpeed() {
        return speed;
    }

    public Double getStartSeconds() {
        return startSeconds;
    }

    public Double getEndSeconds() {
        return endSeconds;
    }

    public boolean isKeepAudio() {
        return keepAudio;
    }

    private void apply(Map<String, Object> values, TaskType taskType) {
        switch (taskType) {
            case IMAGE_RESIZE -> {
                width = intValue("width", values.get("width"), width);
                height = intValue("height", values.get("height"), height);
                keepRatio = booleanValue("keepRatio", values.get("keepRatio"), keepRatio);
                outputFormat = stringValue(values.get("outputFormat"), outputFormat);
                quality = intValue("quality", values.get("quality"), quality);
            }
            case IMAGES_TO_PDF -> {
                pageSize = stringValue(values.get("pageSize"), pageSize);
                orientation = stringValue(values.get("orientation"), orientation);
                marginMm = intValue("marginMm", values.get("marginMm"), marginMm);
                order = orderValue(values.get("order"), order);
            }
            case PDF_TO_IMAGES -> {
                dpi = intValue("dpi", values.get("dpi"), dpi);
                outputFormat = stringValue(values.get("outputFormat"), outputFormat);
            }
            case VIDEO_REVERSE -> {
                keepAudio = booleanValue("keepAudio", values.get("keepAudio"), keepAudio);
                outputFormat = stringValue(values.get("outputFormat"), outputFormat);
                quality = intValue("quality", values.get("quality"), quality);
            }
            case AUDIO_SPEED -> {
                speed = doubleValue("speed", values.get("speed"), speed);
                outputFormat = stringValue(values.get("outputFormat"), outputFormat);
            }
            case AUDIO_MERGE -> {
                outputFormat = stringValue(values.get("outputFormat"), outputFormat);
                order = orderValue(values.get("order"), order);
            }
            case AUDIO_CUT -> {
                startSeconds = doubleValue("startSeconds", values.get("startSeconds"), startSeconds);
                endSeconds = doubleValue("endSeconds", values.get("endSeconds"), endSeconds);
                outputFormat = stringValue(values.get("outputFormat"), outputFormat);
            }
            case DOC_TO_PDF, PDF_TO_DOCX, VIDEO_CONVERT -> {
            }
        }
    }

    private void applyTaskDefaults(TaskType taskType) {
        pageSize = pageSize.toUpperCase(Locale.ROOT);
        orientation = orientation.toLowerCase(Locale.ROOT);

        if (outputFormat != null) {
            outputFormat = outputFormat.toLowerCase(Locale.ROOT);
            return;
        }

        outputFormat = switch (taskType) {
            case IMAGE_RESIZE, PDF_TO_IMAGES -> "png";
            case VIDEO_REVERSE -> "mp4";
            case AUDIO_SPEED, AUDIO_MERGE, AUDIO_CUT -> "mp3";
            default -> outputFormat;
        };
    }

    private void validate(TaskType taskType) {
        if (taskType == TaskType.IMAGE_RESIZE) {
            if (width == null && height == null) {
                throw new IllegalArgumentException("width or height is required");
            }
            validatePositive("width", width);
            validatePositive("height", height);
            validateFormat(outputFormat, IMAGE_FORMATS);
            validateRange("quality", quality, 1, 100);
        } else if (taskType == TaskType.PDF_TO_IMAGES) {
            validateFormat(outputFormat, PDF_TO_IMAGES_FORMATS);
            validateRange("dpi", dpi, 72, 300);
        } else if (taskType == TaskType.VIDEO_REVERSE) {
            validateFormat(outputFormat, VIDEO_FORMATS);
            validateRange("quality", quality, 1, 100);
        } else if (taskType == TaskType.AUDIO_SPEED || taskType == TaskType.AUDIO_MERGE || taskType == TaskType.AUDIO_CUT) {
            validateFormat(outputFormat, AUDIO_FORMATS);
            if (taskType == TaskType.AUDIO_SPEED) {
                validateRange("speed", speed, 0.25, 4.0);
            }
        } else if (taskType == TaskType.IMAGES_TO_PDF) {
            validatePageLayout();
        }

        if (taskType == TaskType.IMAGES_TO_PDF) {
            validateRange("marginMm", marginMm, 0, 50);
        }

        if (taskType == TaskType.AUDIO_CUT) {
            validateAudioCutRange();
        }
    }

    private void validatePageLayout() {
        if (!PAGE_SIZES.contains(pageSize)) {
            throw new IllegalArgumentException("pageSize must be A4 or LETTER");
        }
        if (!ORIENTATIONS.contains(orientation)) {
            throw new IllegalArgumentException("orientation must be portrait or landscape");
        }
    }

    private void validateAudioCutRange() {
        if (startSeconds == null) {
            throw new IllegalArgumentException("startSeconds is required");
        }
        if (endSeconds == null) {
            throw new IllegalArgumentException("endSeconds is required");
        }
        if (startSeconds < 0) {
            throw new IllegalArgumentException("startSeconds must be greater than or equal to 0");
        }
        if (endSeconds <= 0) {
            throw new IllegalArgumentException("endSeconds must be greater than 0");
        }
        if (startSeconds >= endSeconds) {
            throw new IllegalArgumentException("startSeconds must be less than endSeconds");
        }
    }

    private void validateFormat(String value, Set<String> supportedFormats) {
        if (value != null && !supportedFormats.contains(value)) {
            throw new IllegalArgumentException("Unsupported outputFormat: " + value);
        }
    }

    private void validateRange(String name, Integer value, int min, int max) {
        if (value != null && (value < min || value > max)) {
            throw new IllegalArgumentException(name + " must be between " + min + " and " + max);
        }
    }

    private void validateRange(String name, Double value, double min, double max) {
        if (value != null && !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        if (value != null && (value < min || value > max)) {
            throw new IllegalArgumentException(name + " must be between " + min + " and " + max);
        }
    }

    private void validatePositive(String name, Integer value) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException(name + " must be greater than 0");
        }
    }

    private static void putIfPresent(Map<String, Object> values, String key, Object value) {
        if (value != null) {
            values.put(key, value);
        }
    }

    private static String stringValue(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        return value.toString();
    }

    private static Integer intValue(String name, Object value, Integer defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        BigDecimal decimal;
        if (value instanceof Number number) {
            decimal = new BigDecimal(value.toString());
        } else {
            decimal = new BigDecimal(value.toString().trim());
        }
        if (decimal.stripTrailingZeros().scale() > 0) {
            if (name.endsWith("entries")) {
                throw new IllegalArgumentException(name + " must be integers");
            }
            throw new IllegalArgumentException(name + " must be an integer");
        }
        try {
            return decimal.intValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(name + " must be an integer within 32-bit range", e);
        }
    }

    private static Double doubleValue(String name, Object value, Double defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        double parsed;
        if (value instanceof Number number) {
            parsed = number.doubleValue();
        } else {
            parsed = Double.valueOf(value.toString());
        }
        if (!Double.isFinite(parsed)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return parsed;
    }

    private static boolean booleanValue(String name, Object value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        String raw = value.toString().trim();
        if ("true".equalsIgnoreCase(raw)) {
            return true;
        }
        if ("false".equalsIgnoreCase(raw)) {
            return false;
        }
        throw new IllegalArgumentException(name + " must be true or false");
    }

    private static List<Integer> orderValue(Object value, List<Integer> defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof List<?> rawValues)) {
            throw new IllegalArgumentException("order must be an array");
        }

        List<Integer> parsed = new ArrayList<>();
        for (Object rawValue : rawValues) {
            parsed.add(intValue("order entries", rawValue, null));
        }
        return List.copyOf(parsed);
    }
}
