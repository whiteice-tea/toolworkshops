# New Tools Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the first batch of seven ToolWorkshop tools with multi-file backend jobs, zip results, dynamic single-tool run pages, tool directory cards, and one Chinese documentation page per tool.

**Architecture:** Extend the existing `/api/jobs` job pipeline instead of creating separate endpoints per tool. The backend stores uploaded files as a list, persists task params in `meta.json`, dispatches by `TaskType`, and returns either one output file or one zip. The frontend uses a shared tool configuration to render `tools.html`, `run.html?tool=...`, and each static Chinese tool documentation page.

**Tech Stack:** Spring Boot 3.3.5, Java 17, Maven, ffmpeg, LibreOffice, Apache PDFBox, static HTML/CSS/JavaScript, existing Caddy static hosting.

---

## File Structure

Backend files to create:

- `backend/src/main/java/com/toolworkshop/model/InputFileMeta.java`: metadata for each uploaded file in a job.
- `backend/src/main/java/com/toolworkshop/model/ToolParams.java`: parsed and validated task parameters.
- `backend/src/main/java/com/toolworkshop/model/JobResultMode.java`: `SINGLE_FILE` or `ZIP`.
- `backend/src/main/java/com/toolworkshop/convert/ImageConverter.java`: image resize and images-to-PDF processing.
- `backend/src/main/java/com/toolworkshop/convert/PdfConverter.java`: PDF pages-to-images processing.
- `backend/src/main/java/com/toolworkshop/convert/VideoToolConverter.java`: video reverse processing.
- `backend/src/main/java/com/toolworkshop/convert/AudioToolConverter.java`: audio speed, merge, and cut processing.
- `backend/src/main/java/com/toolworkshop/util/ZipUtil.java`: deterministic zip creation.
- `backend/src/test/java/com/toolworkshop/model/TaskTypeTest.java`
- `backend/src/test/java/com/toolworkshop/model/ToolParamsTest.java`
- `backend/src/test/java/com/toolworkshop/service/JobServiceTest.java`
- `backend/src/test/java/com/toolworkshop/util/ZipUtilTest.java`
- `backend/src/test/java/com/toolworkshop/controller/JobControllerTest.java`
- `backend/src/test/java/com/toolworkshop/convert/FfmpegCommandTest.java`

Backend files to modify:

- `backend/pom.xml`: add PDFBox dependency.
- `backend/Dockerfile`: ensure PDFBox image tools and ffmpeg remain available.
- `backend/src/main/java/com/toolworkshop/model/TaskType.java`: add seven task types and helper metadata.
- `backend/src/main/java/com/toolworkshop/model/JobMeta.java`: replace single input fields with `List<InputFileMeta>`, add `params` and `resultMode`.
- `backend/src/main/java/com/toolworkshop/model/VideoTargetFormat.java`: keep for legacy video conversion, but new tools read output format from `ToolParams`.
- `backend/src/main/java/com/toolworkshop/service/JobService.java`: support multi-file upload and zip-capable outputs.
- `backend/src/main/java/com/toolworkshop/controller/JobController.java`: accept `files[]` and `params`.
- `backend/src/main/java/com/toolworkshop/service/ConvertService.java`: dispatch all new tasks.
- `backend/src/main/java/com/toolworkshop/convert/FfmpegConverter.java`: expose command builders used by audio/video tool converters.

Frontend files to create:

- `frontend/assets/js/tools-config.js`: shared metadata for seven tools.
- `frontend/assets/js/tools-page.js`: renders `tools.html` cards from config.
- `frontend/assets/js/run-tool.js`: renders and submits `run.html?tool=...`.
- `frontend/assets/js/tool-doc.js`: fills static tool documentation pages from config.
- `frontend/tools/image-resize.html`
- `frontend/tools/images-to-pdf.html`
- `frontend/tools/pdf-to-images.html`
- `frontend/tools/video-reverse.html`
- `frontend/tools/audio-speed.html`
- `frontend/tools/audio-merge.html`
- `frontend/tools/audio-cut.html`

Frontend files to modify:

- `frontend/tools.html`: convert to config-rendered directory.
- `frontend/run.html`: convert from three hard-coded panels to one dynamic tool runner.
- `frontend/assets/css/style.css`: add directory cards, doc page, dynamic form, file list, and ordering controls.
- `frontend/sitemap.xml`: add seven documentation page URLs.

---

### Task 1: Backend Task Metadata Foundation

**Files:**
- Modify: `backend/src/main/java/com/toolworkshop/model/TaskType.java`
- Create: `backend/src/main/java/com/toolworkshop/model/InputFileMeta.java`
- Create: `backend/src/main/java/com/toolworkshop/model/ToolParams.java`
- Create: `backend/src/main/java/com/toolworkshop/model/JobResultMode.java`
- Test: `backend/src/test/java/com/toolworkshop/model/TaskTypeTest.java`
- Test: `backend/src/test/java/com/toolworkshop/model/ToolParamsTest.java`

- [ ] **Step 1: Write failing tests for new task types**

Create `backend/src/test/java/com/toolworkshop/model/TaskTypeTest.java`:

```java
package com.toolworkshop.model;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTypeTest {

    @Test
    void parsesNewToolTasksCaseInsensitively() {
        assertThat(TaskType.fromString("image_resize")).isEqualTo(TaskType.IMAGE_RESIZE);
        assertThat(TaskType.fromString("IMAGES_TO_PDF")).isEqualTo(TaskType.IMAGES_TO_PDF);
        assertThat(TaskType.fromString("pdf_to_images")).isEqualTo(TaskType.PDF_TO_IMAGES);
        assertThat(TaskType.fromString("video_reverse")).isEqualTo(TaskType.VIDEO_REVERSE);
        assertThat(TaskType.fromString("audio_speed")).isEqualTo(TaskType.AUDIO_SPEED);
        assertThat(TaskType.fromString("audio_merge")).isEqualTo(TaskType.AUDIO_MERGE);
        assertThat(TaskType.fromString("audio_cut")).isEqualTo(TaskType.AUDIO_CUT);
    }

    @Test
    void exposesAllowedExtensionsForEachToolTask() {
        assertThat(TaskType.IMAGE_RESIZE.allowedInputExtensions()).containsExactlyInAnyOrder(".jpg", ".jpeg", ".png", ".webp");
        assertThat(TaskType.IMAGES_TO_PDF.allowedInputExtensions()).containsExactlyInAnyOrder(".jpg", ".jpeg", ".png", ".webp");
        assertThat(TaskType.PDF_TO_IMAGES.allowedInputExtensions()).containsExactly(".pdf");
        assertThat(TaskType.VIDEO_REVERSE.allowedInputExtensions()).containsExactlyInAnyOrder(".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv");
        assertThat(TaskType.AUDIO_SPEED.allowedInputExtensions()).containsExactlyInAnyOrder(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac");
        assertThat(TaskType.AUDIO_MERGE.allowedInputExtensions()).containsExactlyInAnyOrder(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac");
        assertThat(TaskType.AUDIO_CUT.allowedInputExtensions()).containsExactlyInAnyOrder(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac");
    }

    @Test
    void rejectsUnknownTask() {
        assertThatThrownBy(() -> TaskType.fromString("GIF_SPLIT"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported task");
    }

    @Test
    void classifiesMultiFileRequirements() {
        assertThat(TaskType.AUDIO_MERGE.minFiles()).isEqualTo(2);
        assertThat(TaskType.IMAGES_TO_PDF.minFiles()).isEqualTo(1);
        assertThat(TaskType.PDF_TO_IMAGES.maxFiles()).isEqualTo(20);
    }
}
```

- [ ] **Step 2: Write failing tests for params parsing**

Create `backend/src/test/java/com/toolworkshop/model/ToolParamsTest.java`:

```java
package com.toolworkshop.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolParamsTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void parsesImageResizeParams() throws Exception {
        ToolParams params = ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":1280,\"height\":720,\"keepRatio\":true,\"outputFormat\":\"jpg\",\"quality\":82}"
        );

        assertThat(params.getWidth()).isEqualTo(1280);
        assertThat(params.getHeight()).isEqualTo(720);
        assertThat(params.isKeepRatio()).isTrue();
        assertThat(params.getOutputFormat()).isEqualTo("jpg");
        assertThat(params.getQuality()).isEqualTo(82);
    }

    @Test
    void parsesOrderingForImagesToPdf() throws Exception {
        ToolParams params = ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"pageSize\":\"A4\",\"orientation\":\"portrait\",\"marginMm\":10,\"order\":[2,0,1]}"
        );

        assertThat(params.getPageSize()).isEqualTo("A4");
        assertThat(params.getOrientation()).isEqualTo("portrait");
        assertThat(params.getMarginMm()).isEqualTo(10);
        assertThat(params.getOrder()).containsExactly(2, 0, 1);
    }

    @Test
    void validatesAudioCutTimeRange() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_CUT,
            "{\"startSeconds\":30,\"endSeconds\":10,\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("startSeconds must be less than endSeconds");
    }

    @Test
    void providesDefaultsForMissingJson() throws Exception {
        ToolParams params = ToolParams.fromJson(objectMapper, TaskType.PDF_TO_IMAGES, null);

        assertThat(params.getDpi()).isEqualTo(144);
        assertThat(params.getOutputFormat()).isEqualTo("png");
        assertThat(params.asMap()).containsEntry("outputFormat", "png");
    }

    @Test
    void rejectsUnsupportedOutputFormatForAudioSpeed() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_SPEED,
            "{\"speed\":1.25,\"outputFormat\":\"flac\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run:

```powershell
cd backend
mvn -q -Dtest=TaskTypeTest,ToolParamsTest test
```

Expected: compilation fails because `ToolParams`, `InputFileMeta`, `JobResultMode`, and new `TaskType` members do not exist.

- [ ] **Step 4: Add model classes and extend `TaskType`**

Replace `backend/src/main/java/com/toolworkshop/model/TaskType.java` with:

```java
package com.toolworkshop.model;

import java.util.Set;

public enum TaskType {
    DOC_TO_PDF(Set.of(".doc", ".docx"), 1, 1, JobResultMode.SINGLE_FILE),
    PDF_TO_DOCX(Set.of(".pdf"), 1, 1, JobResultMode.SINGLE_FILE),
    VIDEO_CONVERT(Set.of(".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv"), 1, 1, JobResultMode.SINGLE_FILE),
    IMAGE_RESIZE(Set.of(".jpg", ".jpeg", ".png", ".webp"), 1, 100, JobResultMode.ZIP),
    IMAGES_TO_PDF(Set.of(".jpg", ".jpeg", ".png", ".webp"), 1, 100, JobResultMode.SINGLE_FILE),
    PDF_TO_IMAGES(Set.of(".pdf"), 1, 20, JobResultMode.ZIP),
    VIDEO_REVERSE(Set.of(".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv"), 1, 20, JobResultMode.ZIP),
    AUDIO_SPEED(Set.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"), 1, 100, JobResultMode.ZIP),
    AUDIO_MERGE(Set.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"), 2, 100, JobResultMode.SINGLE_FILE),
    AUDIO_CUT(Set.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"), 1, 100, JobResultMode.ZIP);

    private final Set<String> allowedInputExtensions;
    private final int minFiles;
    private final int maxFiles;
    private final JobResultMode defaultResultMode;

    TaskType(Set<String> allowedInputExtensions, int minFiles, int maxFiles, JobResultMode defaultResultMode) {
        this.allowedInputExtensions = allowedInputExtensions;
        this.minFiles = minFiles;
        this.maxFiles = maxFiles;
        this.defaultResultMode = defaultResultMode;
    }

    public Set<String> allowedInputExtensions() {
        return allowedInputExtensions;
    }

    public int minFiles() {
        return minFiles;
    }

    public int maxFiles() {
        return maxFiles;
    }

    public JobResultMode defaultResultMode() {
        return defaultResultMode;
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
```

Create `backend/src/main/java/com/toolworkshop/model/JobResultMode.java`:

```java
package com.toolworkshop.model;

public enum JobResultMode {
    SINGLE_FILE,
    ZIP
}
```

Create `backend/src/main/java/com/toolworkshop/model/InputFileMeta.java`:

```java
package com.toolworkshop.model;

public class InputFileMeta {
    private String originalFilename;
    private String extension;
    private String path;
    private long sizeBytes;
    private int orderIndex;

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }
}
```

Create `backend/src/main/java/com/toolworkshop/model/ToolParams.java` with defaults and validation:

```java
package com.toolworkshop.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ToolParams {
    private static final Set<String> IMAGE_OUTPUTS = Set.of("jpg", "png", "webp");
    private static final Set<String> AUDIO_OUTPUTS = Set.of("mp3", "wav");
    private static final Set<String> VIDEO_OUTPUTS = Set.of("mp4", "m4v", "mkv", "mov", "avi", "webm");

    private int width;
    private int height;
    private boolean keepRatio = true;
    private String outputFormat;
    private int quality = 82;
    private String pageSize = "A4";
    private String orientation = "portrait";
    private int marginMm = 10;
    private List<Integer> order = new ArrayList<>();
    private int dpi = 144;
    private boolean keepAudio = false;
    private double speed = 1.0;
    private double startSeconds;
    private double endSeconds;

    public static ToolParams fromJson(ObjectMapper objectMapper, TaskType taskType, String rawJson) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (rawJson != null && !rawJson.isBlank()) {
            try {
                map = objectMapper.readValue(rawJson, new TypeReference<>() {});
            } catch (Exception e) {
                throw new IllegalArgumentException("params must be valid JSON");
            }
        }

        ToolParams params = new ToolParams();
        params.outputFormat = defaultOutputFormat(taskType);
        params.apply(map);
        params.validate(taskType);
        return params;
    }

    private void apply(Map<String, Object> map) {
        width = intValue(map.get("width"), width);
        height = intValue(map.get("height"), height);
        keepRatio = boolValue(map.get("keepRatio"), keepRatio);
        outputFormat = normalizedString(map.get("outputFormat"), outputFormat);
        quality = intValue(map.get("quality"), quality);
        pageSize = normalizedString(map.get("pageSize"), pageSize);
        orientation = normalizedString(map.get("orientation"), orientation);
        marginMm = intValue(map.get("marginMm"), marginMm);
        dpi = intValue(map.get("dpi"), dpi);
        keepAudio = boolValue(map.get("keepAudio"), keepAudio);
        speed = doubleValue(map.get("speed"), speed);
        startSeconds = doubleValue(map.get("startSeconds"), startSeconds);
        endSeconds = doubleValue(map.get("endSeconds"), endSeconds);
        order = orderValue(map.get("order"));
    }

    private void validate(TaskType taskType) {
        switch (taskType) {
            case IMAGE_RESIZE -> {
                if (width <= 0 && height <= 0) {
                    throw new IllegalArgumentException("width or height is required");
                }
                requireFormat(IMAGE_OUTPUTS, outputFormat);
                if (quality < 1 || quality > 100) {
                    throw new IllegalArgumentException("quality must be between 1 and 100");
                }
            }
            case IMAGES_TO_PDF -> {
                if (!Set.of("A4", "LETTER").contains(pageSize.toUpperCase(Locale.ROOT))) {
                    throw new IllegalArgumentException("Unsupported pageSize");
                }
                if (!Set.of("portrait", "landscape").contains(orientation)) {
                    throw new IllegalArgumentException("Unsupported orientation");
                }
                if (marginMm < 0 || marginMm > 50) {
                    throw new IllegalArgumentException("marginMm must be between 0 and 50");
                }
            }
            case PDF_TO_IMAGES -> {
                requireFormat(Set.of("png"), outputFormat);
                if (dpi < 72 || dpi > 300) {
                    throw new IllegalArgumentException("dpi must be between 72 and 300");
                }
            }
            case VIDEO_REVERSE -> {
                requireFormat(VIDEO_OUTPUTS, outputFormat);
                if (quality < 1 || quality > 100) {
                    throw new IllegalArgumentException("quality must be between 1 and 100");
                }
            }
            case AUDIO_SPEED -> {
                requireFormat(AUDIO_OUTPUTS, outputFormat);
                if (speed < 0.25 || speed > 4.0) {
                    throw new IllegalArgumentException("speed must be between 0.25 and 4.0");
                }
            }
            case AUDIO_MERGE -> requireFormat(AUDIO_OUTPUTS, outputFormat);
            case AUDIO_CUT -> {
                requireFormat(AUDIO_OUTPUTS, outputFormat);
                if (startSeconds < 0 || endSeconds <= 0 || startSeconds >= endSeconds) {
                    throw new IllegalArgumentException("startSeconds must be less than endSeconds");
                }
            }
            default -> {
            }
        }
    }

    public Map<String, Object> asMap() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("width", width);
        result.put("height", height);
        result.put("keepRatio", keepRatio);
        result.put("outputFormat", outputFormat);
        result.put("quality", quality);
        result.put("pageSize", pageSize);
        result.put("orientation", orientation);
        result.put("marginMm", marginMm);
        result.put("order", order);
        result.put("dpi", dpi);
        result.put("keepAudio", keepAudio);
        result.put("speed", speed);
        result.put("startSeconds", startSeconds);
        result.put("endSeconds", endSeconds);
        return result;
    }

    private static String defaultOutputFormat(TaskType taskType) {
        return switch (taskType) {
            case IMAGE_RESIZE -> "jpg";
            case PDF_TO_IMAGES -> "png";
            case VIDEO_REVERSE -> "mp4";
            case AUDIO_SPEED, AUDIO_MERGE, AUDIO_CUT -> "mp3";
            default -> "";
        };
    }

    private static void requireFormat(Set<String> allowed, String value) {
        if (!allowed.contains(value)) {
            throw new IllegalArgumentException("Unsupported outputFormat: " + value);
        }
    }

    private static int intValue(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Integer.parseInt(text);
        }
        return fallback;
    }

    private static double doubleValue(Object value, double fallback) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Double.parseDouble(text);
        }
        return fallback;
    }

    private static boolean boolValue(Object value, boolean fallback) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text && !text.isBlank()) {
            return Boolean.parseBoolean(text);
        }
        return fallback;
    }

    private static String normalizedString(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value).trim();
        return text.isBlank() ? fallback : text.toLowerCase(Locale.ROOT);
    }

    private static List<Integer> orderValue(Object value) {
        List<Integer> result = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Number number) {
                    result.add(number.intValue());
                }
            }
        }
        return result;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isKeepRatio() { return keepRatio; }
    public String getOutputFormat() { return outputFormat; }
    public int getQuality() { return quality; }
    public String getPageSize() { return pageSize; }
    public String getOrientation() { return orientation; }
    public int getMarginMm() { return marginMm; }
    public List<Integer> getOrder() { return order; }
    public int getDpi() { return dpi; }
    public boolean isKeepAudio() { return keepAudio; }
    public double getSpeed() { return speed; }
    public double getStartSeconds() { return startSeconds; }
    public double getEndSeconds() { return endSeconds; }
}
```

- [ ] **Step 5: Run tests**

Run:

```powershell
cd backend
mvn -q -Dtest=TaskTypeTest,ToolParamsTest test
```

Expected: tests pass.

- [ ] **Step 6: Commit**

Run:

```powershell
git add backend/src/main/java/com/toolworkshop/model backend/src/test/java/com/toolworkshop/model
git commit -m "feat: add tool task metadata"
```

---

### Task 2: Multi-File Job Persistence

**Files:**
- Modify: `backend/src/main/java/com/toolworkshop/model/JobMeta.java`
- Modify: `backend/src/main/java/com/toolworkshop/service/JobService.java`
- Test: `backend/src/test/java/com/toolworkshop/service/JobServiceTest.java`

- [ ] **Step 1: Write failing `JobService` tests**

Create `backend/src/test/java/com/toolworkshop/service/JobServiceTest.java`:

```java
package com.toolworkshop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JobServiceTest {

    @TempDir
    Path jobsRoot;

    @Test
    void createsMultiFileJobAndPersistsUploadedFiles() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        JobService service = new JobService(mapper, jobsRoot.toString(), 600);
        List<MockMultipartFile> files = List.of(
            new MockMultipartFile("files", "a.png", "image/png", "a".getBytes()),
            new MockMultipartFile("files", "b.jpg", "image/jpeg", "b".getBytes())
        );

        JobMeta meta = service.createJob(
            files.stream().map(file -> file.getOriginalFilename()).toList(),
            TaskType.IMAGES_TO_PDF,
            null,
            QualityPreset.MEDIUM,
            Map.of("pageSize", "A4")
        );
        service.saveUploadedFiles(meta, files);

        JobMeta saved = service.readMeta(meta.getJobId());
        assertThat(saved.getInputFiles()).hasSize(2);
        assertThat(saved.getInputFiles()).extracting(InputFileMeta::getOriginalFilename).containsExactly("a.png", "b.jpg");
        assertThat(saved.getParams()).containsEntry("pageSize", "A4");
        assertThat(saved.getResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(Files.readString(Path.of(saved.getInputFiles().get(0).getPath()))).isEqualTo("a");
        assertThat(Files.readString(Path.of(saved.getInputFiles().get(1).getPath()))).isEqualTo("b");
    }

    @Test
    void usesZipOutputForBatchDefaultTasks() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        JobService service = new JobService(mapper, jobsRoot.toString(), 600);

        JobMeta meta = service.createJob(
            List.of("a.pdf"),
            TaskType.PDF_TO_IMAGES,
            null,
            QualityPreset.MEDIUM,
            Map.of("dpi", 144)
        );

        assertThat(meta.getOutputFilename()).endsWith(".zip");
        assertThat(meta.getOutputPath()).endsWith("output.zip");
        assertThat(meta.getResultMode()).isEqualTo(JobResultMode.ZIP);
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn -q -Dtest=JobServiceTest test
```

Expected: compilation fails because `JobMeta` and `JobService` do not expose multi-file APIs.

- [ ] **Step 3: Replace `JobMeta` fields**

Modify `backend/src/main/java/com/toolworkshop/model/JobMeta.java` so it includes these fields and accessors while preserving existing status/token/time fields:

```java
private java.util.List<InputFileMeta> inputFiles = new java.util.ArrayList<>();
private java.util.Map<String, Object> params = new java.util.LinkedHashMap<>();
private JobResultMode resultMode;
```

Keep legacy getters `getInputPath()` and `getInputFilename()` as read-only compatibility helpers for the first file:

```java
public String getInputFilename() {
    return inputFiles == null || inputFiles.isEmpty() ? null : inputFiles.get(0).getOriginalFilename();
}

public String getInputPath() {
    return inputFiles == null || inputFiles.isEmpty() ? null : inputFiles.get(0).getPath();
}
```

Remove setters for legacy `inputFilename` and `inputPath` after all compile errors are resolved in this task.

- [ ] **Step 4: Add `JobService.createJob` and `saveUploadedFiles` overloads**

In `backend/src/main/java/com/toolworkshop/service/JobService.java`, replace the old `createJob(String originalFilename, String inputExt, ...)` path with a multi-file method:

```java
public JobMeta createJob(
    List<String> originalFilenames,
    TaskType taskType,
    VideoTargetFormat targetFormat,
    QualityPreset quality,
    Map<String, Object> params
) {
    String jobId = UUID.randomUUID().toString();
    Instant now = Instant.now();
    Path jobDir = getJobDir(jobId);

    try {
        FileUtil.ensureDirectory(jobDir);
    } catch (IOException e) {
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create job directory", e);
    }

    List<InputFileMeta> inputFiles = new ArrayList<>();
    for (int i = 0; i < originalFilenames.size(); i++) {
        String safeInputName = FileUtil.sanitizeFileName(originalFilenames.get(i));
        String extension = FileUtil.extensionLower(safeInputName);
        InputFileMeta input = new InputFileMeta();
        input.setOriginalFilename(safeInputName);
        input.setExtension(extension);
        input.setPath(jobDir.resolve("input-" + String.format("%03d", i + 1) + extension).toString());
        input.setOrderIndex(i);
        inputFiles.add(input);
    }

    String baseName = FileUtil.baseName(inputFiles.get(0).getOriginalFilename());
    JobResultMode resultMode = resolveResultMode(taskType, originalFilenames.size());
    String outputExt = resolveOutputExtension(taskType, targetFormat, params, resultMode);

    JobMeta meta = new JobMeta();
    meta.setJobId(jobId);
    meta.setTaskType(taskType);
    meta.setTargetFormat(targetFormat);
    meta.setQuality(quality);
    meta.setStatus(JobStatus.QUEUED);
    meta.setMessage("Job queued");
    meta.setToken(UUID.randomUUID().toString().replace("-", ""));
    meta.setInputFiles(inputFiles);
    meta.setParams(params == null ? new java.util.LinkedHashMap<>() : new java.util.LinkedHashMap<>(params));
    meta.setResultMode(resultMode);
    meta.setOutputPath(jobDir.resolve("output." + outputExt).toString());
    meta.setOutputFilename(baseName + "." + outputExt);
    meta.setCreatedAt(now);
    meta.setLastAccessAt(now);
    meta.setExpiresAt(now.plusSeconds(ttlSeconds));

    writeMeta(meta);
    return meta;
}

public void saveUploadedFiles(JobMeta meta, List<? extends MultipartFile> multipartFiles) {
    try {
        for (int i = 0; i < multipartFiles.size(); i++) {
            MultipartFile file = multipartFiles.get(i);
            InputFileMeta input = meta.getInputFiles().get(i);
            Files.copy(file.getInputStream(), Path.of(input.getPath()), StandardCopyOption.REPLACE_EXISTING);
            input.setSizeBytes(file.getSize());
        }
        writeMeta(meta);
    } catch (IOException e) {
        deleteJob(meta.getJobId());
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save uploaded file", e);
    }
}
```

Add helpers:

```java
private JobResultMode resolveResultMode(TaskType taskType, int fileCount) {
    if (taskType == TaskType.IMAGE_RESIZE && fileCount == 1) {
        return JobResultMode.SINGLE_FILE;
    }
    if (taskType == TaskType.VIDEO_REVERSE && fileCount == 1) {
        return JobResultMode.SINGLE_FILE;
    }
    if (taskType == TaskType.AUDIO_SPEED && fileCount == 1) {
        return JobResultMode.SINGLE_FILE;
    }
    if (taskType == TaskType.AUDIO_CUT && fileCount == 1) {
        return JobResultMode.SINGLE_FILE;
    }
    return taskType.defaultResultMode();
}

private String resolveOutputExtension(TaskType taskType, VideoTargetFormat targetFormat, Map<String, Object> params, JobResultMode resultMode) {
    if (resultMode == JobResultMode.ZIP) {
        return "zip";
    }
    return switch (taskType) {
        case DOC_TO_PDF -> "pdf";
        case PDF_TO_DOCX -> "docx";
        case VIDEO_CONVERT -> {
            if (targetFormat == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "targetFormat is required for VIDEO_CONVERT");
            }
            yield targetFormat.extension();
        }
        case IMAGES_TO_PDF -> "pdf";
        case IMAGE_RESIZE, PDF_TO_IMAGES, VIDEO_REVERSE, AUDIO_SPEED, AUDIO_MERGE, AUDIO_CUT -> {
            Object raw = params == null ? null : params.get("outputFormat");
            yield raw == null ? defaultOutputExtension(taskType) : String.valueOf(raw).toLowerCase(java.util.Locale.ROOT);
        }
    };
}

private String defaultOutputExtension(TaskType taskType) {
    return switch (taskType) {
        case IMAGE_RESIZE -> "jpg";
        case PDF_TO_IMAGES -> "png";
        case VIDEO_REVERSE -> "mp4";
        case AUDIO_SPEED, AUDIO_MERGE, AUDIO_CUT -> "mp3";
        default -> "bin";
    };
}
```

- [ ] **Step 5: Run tests**

Run:

```powershell
cd backend
mvn -q -Dtest=JobServiceTest test
```

Expected: tests pass.

- [ ] **Step 6: Run compile**

Run:

```powershell
cd backend
mvn -q -DskipTests compile
```

Expected: compile succeeds. If compile failures reference removed `setInputPath` or `setInputFilename`, update that caller to use `getInputFiles().get(0)`.

- [ ] **Step 7: Commit**

Run:

```powershell
git add backend/src/main/java/com/toolworkshop/model/JobMeta.java backend/src/main/java/com/toolworkshop/service/JobService.java backend/src/test/java/com/toolworkshop/service/JobServiceTest.java
git commit -m "feat: support multi-file job metadata"
```

---

### Task 3: Controller Multi-File Upload and Validation

**Files:**
- Modify: `backend/src/main/java/com/toolworkshop/controller/JobController.java`
- Test: `backend/src/test/java/com/toolworkshop/controller/JobControllerTest.java`

- [ ] **Step 1: Write controller tests**

Create `backend/src/test/java/com/toolworkshop/controller/JobControllerTest.java`:

```java
package com.toolworkshop.controller;

import com.toolworkshop.model.CreateJobResponse;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.service.ConvertService;
import com.toolworkshop.service.JobService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobController.class)
class JobControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    JobService jobService;

    @MockBean
    ConvertService convertService;

    @Test
    void acceptsFilesArrayAndParams() throws Exception {
        MockMultipartFile first = new MockMultipartFile("files", "a.png", "image/png", "a".getBytes());
        MockMultipartFile second = new MockMultipartFile("files", "b.png", "image/png", "b".getBytes());
        com.toolworkshop.model.JobMeta meta = new com.toolworkshop.model.JobMeta();
        meta.setJobId("11111111-1111-1111-1111-111111111111");
        when(jobService.createJob(any(), any(), any(), any(), any())).thenReturn(meta);
        when(jobService.getTtlSeconds()).thenReturn(600L);

        mockMvc.perform(multipart("/api/jobs")
                .file(first)
                .file(second)
                .param("task", "IMAGES_TO_PDF")
                .param("params", "{\"pageSize\":\"A4\",\"orientation\":\"portrait\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value("11111111-1111-1111-1111-111111111111"))
            .andExpect(jsonPath("$.status").value("QUEUED"));

        verify(jobService).saveUploadedFiles(any(), any());
        verify(convertService).submit(any());
    }

    @Test
    void rejectsUnsupportedExtension() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "bad.txt", "text/plain", "x".getBytes());

        mockMvc.perform(multipart("/api/jobs")
                .file(file)
                .param("task", "IMAGE_RESIZE")
                .param("params", "{\"width\":100,\"outputFormat\":\"jpg\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsTooFewFilesForMerge() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "one.mp3", "audio/mpeg", "x".getBytes());

        mockMvc.perform(multipart("/api/jobs")
                .file(file)
                .param("task", "AUDIO_MERGE")
                .param("params", "{\"outputFormat\":\"mp3\"}"))
            .andExpect(status().isBadRequest());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn -q -Dtest=JobControllerTest test
```

Expected: tests fail because controller only accepts `file`.

- [ ] **Step 3: Update `JobController.createJob` signature and validation**

Modify `createJob` in `backend/src/main/java/com/toolworkshop/controller/JobController.java`:

```java
@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public CreateJobResponse createJob(
    @RequestParam(value = "files", required = false) java.util.List<MultipartFile> files,
    @RequestParam(value = "file", required = false) MultipartFile legacyFile,
    @RequestParam("task") String taskRaw,
    @RequestParam(value = "targetFormat", required = false) String targetFormatRaw,
    @RequestParam(value = "quality", required = false) String qualityRaw,
    @RequestParam(value = "params", required = false) String paramsRaw
) {
    java.util.List<MultipartFile> uploadFiles = normalizeFiles(files, legacyFile);
    TaskType taskType;
    VideoTargetFormat targetFormat = null;
    QualityPreset quality;
    ToolParams toolParams;

    try {
        taskType = TaskType.fromString(taskRaw);
        quality = QualityPreset.fromStringOrDefault(qualityRaw);
        if (taskType == TaskType.VIDEO_CONVERT) {
            targetFormat = VideoTargetFormat.fromString(targetFormatRaw);
        }
        toolParams = ToolParams.fromJson(objectMapper, taskType, paramsRaw);
        validateFileCount(taskType, uploadFiles);
        validateInputExtensions(taskType, uploadFiles);
    } catch (IllegalArgumentException e) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    JobMeta meta = jobService.createJob(
        uploadFiles.stream().map(MultipartFile::getOriginalFilename).toList(),
        taskType,
        targetFormat,
        quality,
        toolParams.asMap()
    );
    jobService.saveUploadedFiles(meta, uploadFiles);
    convertService.submit(meta);

    return new CreateJobResponse(meta.getJobId(), JobStatus.QUEUED, jobService.getTtlSeconds());
}
```

Inject `ObjectMapper` in the controller constructor:

```java
private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

public JobController(JobService jobService, ConvertService convertService, com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
    this.jobService = jobService;
    this.convertService = convertService;
    this.objectMapper = objectMapper;
}
```

Add helper methods:

```java
private java.util.List<MultipartFile> normalizeFiles(java.util.List<MultipartFile> files, MultipartFile legacyFile) {
    java.util.List<MultipartFile> result = new java.util.ArrayList<>();
    if (files != null) {
        result.addAll(files.stream().filter(file -> file != null && !file.isEmpty()).toList());
    }
    if (result.isEmpty() && legacyFile != null && !legacyFile.isEmpty()) {
        result.add(legacyFile);
    }
    if (result.isEmpty()) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "files are required");
    }
    return result;
}

private void validateFileCount(TaskType taskType, java.util.List<MultipartFile> files) {
    if (files.size() < taskType.minFiles()) {
        throw new IllegalArgumentException("At least " + taskType.minFiles() + " file(s) are required");
    }
    if (files.size() > taskType.maxFiles()) {
        throw new IllegalArgumentException("At most " + taskType.maxFiles() + " file(s) are allowed");
    }
}

private void validateInputExtensions(TaskType taskType, java.util.List<MultipartFile> files) {
    for (MultipartFile file : files) {
        String originalName = FileUtil.sanitizeFileName(file.getOriginalFilename());
        String extension = FileUtil.extensionLower(originalName);
        if (!FileUtil.isAllowedExtension(extension, taskType.allowedInputExtensions())) {
            throw new IllegalArgumentException("Unsupported input extension for task: " + extension);
        }
    }
}
```

Remove the old controller-local extension sets after validation uses `TaskType.allowedInputExtensions()`.

- [ ] **Step 4: Run controller tests**

Run:

```powershell
cd backend
mvn -q -Dtest=JobControllerTest test
```

Expected: tests pass.

- [ ] **Step 5: Run backend test suite**

Run:

```powershell
cd backend
mvn -q test
```

Expected: all tests pass.

- [ ] **Step 6: Commit**

Run:

```powershell
git add backend/src/main/java/com/toolworkshop/controller/JobController.java backend/src/test/java/com/toolworkshop/controller/JobControllerTest.java
git commit -m "feat: accept multi-file job uploads"
```

---

### Task 4: Zip Utility and Output Naming

**Files:**
- Create: `backend/src/main/java/com/toolworkshop/util/ZipUtil.java`
- Test: `backend/src/test/java/com/toolworkshop/util/ZipUtilTest.java`

- [ ] **Step 1: Write failing zip utility tests**

Create `backend/src/test/java/com/toolworkshop/util/ZipUtilTest.java`:

```java
package com.toolworkshop.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipFile;

import static org.assertj.core.api.Assertions.assertThat;

class ZipUtilTest {

    @TempDir
    Path dir;

    @Test
    void createsZipWithDeterministicEntryNames() throws Exception {
        Path first = dir.resolve("one.txt");
        Path second = dir.resolve("two.txt");
        Files.writeString(first, "one");
        Files.writeString(second, "two");
        Path output = dir.resolve("output.zip");

        Map<String, Path> entries = new LinkedHashMap<>();
        entries.put("page-001.txt", first);
        entries.put("nested/page-002.txt", second);

        ZipUtil.createZip(output, entries);

        try (ZipFile zip = new ZipFile(output.toFile())) {
            assertThat(zip.getEntry("page-001.txt")).isNotNull();
            assertThat(zip.getEntry("nested/page-002.txt")).isNotNull();
            assertThat(new String(zip.getInputStream(zip.getEntry("page-001.txt")).readAllBytes())).isEqualTo("one");
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn -q -Dtest=ZipUtilTest test
```

Expected: compilation fails because `ZipUtil` does not exist.

- [ ] **Step 3: Implement `ZipUtil`**

Create `backend/src/main/java/com/toolworkshop/util/ZipUtil.java`:

```java
package com.toolworkshop.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ZipUtil {
    private ZipUtil() {
    }

    public static void createZip(Path outputPath, Map<String, Path> entries) throws IOException {
        FileUtil.ensureDirectory(outputPath.getParent());
        try (OutputStream fileOut = Files.newOutputStream(outputPath);
             ZipOutputStream zipOut = new ZipOutputStream(fileOut)) {
            for (Map.Entry<String, Path> entry : entries.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(normalizeEntryName(entry.getKey()));
                zipOut.putNextEntry(zipEntry);
                try (InputStream input = Files.newInputStream(entry.getValue())) {
                    input.transferTo(zipOut);
                }
                zipOut.closeEntry();
            }
        }
    }

    private static String normalizeEntryName(String raw) {
        String value = raw.replace('\\', '/');
        while (value.startsWith("/")) {
            value = value.substring(1);
        }
        if (value.contains("..")) {
            throw new IllegalArgumentException("zip entry must not contain ..");
        }
        return value;
    }
}
```

- [ ] **Step 4: Run zip tests**

Run:

```powershell
cd backend
mvn -q -Dtest=ZipUtilTest test
```

Expected: tests pass.

- [ ] **Step 5: Commit**

Run:

```powershell
git add backend/src/main/java/com/toolworkshop/util/ZipUtil.java backend/src/test/java/com/toolworkshop/util/ZipUtilTest.java
git commit -m "feat: add deterministic zip utility"
```

---

### Task 5: Image and PDF Tool Converters

**Files:**
- Modify: `backend/pom.xml`
- Create: `backend/src/main/java/com/toolworkshop/convert/ImageConverter.java`
- Create: `backend/src/main/java/com/toolworkshop/convert/PdfConverter.java`
- Modify: `backend/src/main/java/com/toolworkshop/service/ConvertService.java`

- [ ] **Step 1: Add PDFBox dependency**

Modify `backend/pom.xml` inside `<dependencies>`:

```xml
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version>3.0.3</version>
</dependency>
```

- [ ] **Step 2: Verify dependency resolves**

Run:

```powershell
cd backend
mvn -q -DskipTests compile
```

Expected: compile succeeds or downloads PDFBox. If network is unavailable, rerun with the approved network/escalation path for Maven.

- [ ] **Step 3: Create `ImageConverter`**

Create `backend/src/main/java/com/toolworkshop/convert/ImageConverter.java`:

```java
package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ZipUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ImageConverter {

    public void resize(JobMeta meta, ToolParams params) throws Exception {
        Map<String, Path> zipEntries = new LinkedHashMap<>();
        for (InputFileMeta input : meta.getInputFiles()) {
            Path source = Path.of(input.getPath());
            Path output = outputPathFor(meta, input, params.getOutputFormat());
            resizeOne(source, output, params);
            if (meta.getResultMode() == JobResultMode.ZIP) {
                zipEntries.put(FileUtil.baseName(input.getOriginalFilename()) + "." + params.getOutputFormat(), output);
            }
        }
        if (meta.getResultMode() == JobResultMode.ZIP) {
            ZipUtil.createZip(Path.of(meta.getOutputPath()), zipEntries);
        }
    }

    public void imagesToPdf(JobMeta meta, ToolParams params) throws Exception {
        List<InputFileMeta> ordered = orderedInputs(meta, params);
        try (PDDocument document = new PDDocument()) {
            for (InputFileMeta input : ordered) {
                BufferedImage image = ImageIO.read(Path.of(input.getPath()).toFile());
                if (image == null) {
                    throw new RuntimeException("Image read failed: " + input.getOriginalFilename());
                }
                PDRectangle pageSize = pageRectangle(params);
                PDPage page = new PDPage(pageSize);
                document.addPage(page);
                PDImageXObject pdImage = PDImageXObject.createFromFile(input.getPath(), document);
                float margin = (float) (params.getMarginMm() * 72.0 / 25.4);
                float availableWidth = pageSize.getWidth() - margin * 2;
                float availableHeight = pageSize.getHeight() - margin * 2;
                float scale = Math.min(availableWidth / image.getWidth(), availableHeight / image.getHeight());
                float drawWidth = image.getWidth() * scale;
                float drawHeight = image.getHeight() * scale;
                float x = margin + (availableWidth - drawWidth) / 2;
                float y = margin + (availableHeight - drawHeight) / 2;
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.drawImage(pdImage, x, y, drawWidth, drawHeight);
                }
            }
            document.save(meta.getOutputPath());
        }
    }

    private void resizeOne(Path source, Path output, ToolParams params) throws Exception {
        BufferedImage original = ImageIO.read(source.toFile());
        if (original == null) {
            throw new RuntimeException("Image read failed: " + source.getFileName());
        }
        int width = params.getWidth() > 0 ? params.getWidth() : original.getWidth();
        int height = params.getHeight() > 0 ? params.getHeight() : original.getHeight();
        if (params.isKeepRatio()) {
            double ratio = Math.min(width / (double) original.getWidth(), height / (double) original.getHeight());
            width = Math.max(1, (int) Math.round(original.getWidth() * ratio));
            height = Math.max(1, (int) Math.round(original.getHeight() * ratio));
        }
        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(original, 0, 0, width, height, null);
        graphics.dispose();
        writeImage(resized, output, params.getOutputFormat(), params.getQuality());
    }

    private void writeImage(BufferedImage image, Path output, String format, int quality) throws Exception {
        FileUtil.ensureDirectory(output.getParent());
        if ("jpg".equals(format) || "jpeg".equals(format)) {
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
            ImageWriter writer = writers.next();
            try (ImageOutputStream stream = ImageIO.createImageOutputStream(output.toFile())) {
                writer.setOutput(stream);
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(Math.max(0.01f, Math.min(1f, quality / 100f)));
                writer.write(null, new IIOImage(image, null, null), param);
            } finally {
                writer.dispose();
            }
        } else {
            ImageIO.write(image, format, output.toFile());
        }
    }

    private Path outputPathFor(JobMeta meta, InputFileMeta input, String outputFormat) {
        if (meta.getResultMode() == JobResultMode.SINGLE_FILE) {
            return Path.of(meta.getOutputPath());
        }
        return Path.of(meta.getOutputPath()).getParent().resolve(FileUtil.baseName(input.getOriginalFilename()) + "." + outputFormat);
    }

    private List<InputFileMeta> orderedInputs(JobMeta meta, ToolParams params) {
        if (params.getOrder().isEmpty()) {
            return meta.getInputFiles();
        }
        return params.getOrder().stream()
            .filter(index -> index >= 0 && index < meta.getInputFiles().size())
            .map(index -> meta.getInputFiles().get(index))
            .toList();
    }

    private PDRectangle pageRectangle(ToolParams params) {
        PDRectangle base = "letter".equalsIgnoreCase(params.getPageSize()) ? PDRectangle.LETTER : PDRectangle.A4;
        return "landscape".equalsIgnoreCase(params.getOrientation())
            ? new PDRectangle(base.getHeight(), base.getWidth())
            : base;
    }
}
```

- [ ] **Step 4: Create `PdfConverter`**

Create `backend/src/main/java/com/toolworkshop/convert/PdfConverter.java`:

```java
package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ZipUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class PdfConverter {

    public void pdfToImages(JobMeta meta, ToolParams params) throws Exception {
        Map<String, Path> entries = new LinkedHashMap<>();
        Path jobDir = Path.of(meta.getOutputPath()).getParent();
        boolean multiPdf = meta.getInputFiles().size() > 1;

        for (InputFileMeta input : meta.getInputFiles()) {
            Path inputPath = Path.of(input.getPath());
            String folder = multiPdf ? FileUtil.baseName(input.getOriginalFilename()) + "/" : "";
            try (PDDocument document = Loader.loadPDF(inputPath.toFile())) {
                PDFRenderer renderer = new PDFRenderer(document);
                for (int page = 0; page < document.getNumberOfPages(); page++) {
                    BufferedImage image = renderer.renderImageWithDPI(page, params.getDpi(), ImageType.RGB);
                    String fileName = "page-" + String.format("%03d", page + 1) + ".png";
                    Path output = jobDir.resolve(folder.replace("/", "-") + fileName);
                    ImageIO.write(image, "png", output.toFile());
                    entries.put(folder + fileName, output);
                }
            }
        }

        ZipUtil.createZip(Path.of(meta.getOutputPath()), entries);
    }
}
```

- [ ] **Step 5: Wire image/PDF converters in `ConvertService`**

Inject converters:

```java
private final ImageConverter imageConverter;
private final PdfConverter pdfConverter;
private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
```

Update constructor parameters and assignments:

```java
ImageConverter imageConverter,
PdfConverter pdfConverter,
com.fasterxml.jackson.databind.ObjectMapper objectMapper,
```

Inside `runConversion`, create params before dispatch:

```java
ToolParams params = ToolParams.fromJson(objectMapper, meta.getTaskType(), objectMapper.writeValueAsString(meta.getParams()));
```

Add dispatch branches:

```java
if (meta.getTaskType() == TaskType.IMAGE_RESIZE) {
    imageConverter.resize(meta, params);
} else if (meta.getTaskType() == TaskType.IMAGES_TO_PDF) {
    imageConverter.imagesToPdf(meta, params);
} else if (meta.getTaskType() == TaskType.PDF_TO_IMAGES) {
    pdfConverter.pdfToImages(meta, params);
} else if (meta.getTaskType() == TaskType.DOC_TO_PDF) {
    officeConverter.convertDocToPdf(inputPath, outputPath);
} else if (meta.getTaskType() == TaskType.PDF_TO_DOCX) {
    officeConverter.convertPdfToDocx(inputPath, outputPath);
} else {
    ffmpegConverter.convert(inputPath, outputPath, meta.getTargetFormat(), meta.getQuality());
}
```

- [ ] **Step 6: Run compile**

Run:

```powershell
cd backend
mvn -q -DskipTests compile
```

Expected: compile succeeds.

- [ ] **Step 7: Commit**

Run:

```powershell
git add backend/pom.xml backend/src/main/java/com/toolworkshop/convert/ImageConverter.java backend/src/main/java/com/toolworkshop/convert/PdfConverter.java backend/src/main/java/com/toolworkshop/service/ConvertService.java
git commit -m "feat: add image and pdf converters"
```

---

### Task 6: Audio and Video Tool Converters

**Files:**
- Modify: `backend/src/main/java/com/toolworkshop/convert/FfmpegConverter.java`
- Create: `backend/src/main/java/com/toolworkshop/convert/VideoToolConverter.java`
- Create: `backend/src/main/java/com/toolworkshop/convert/AudioToolConverter.java`
- Modify: `backend/src/main/java/com/toolworkshop/service/ConvertService.java`
- Test: `backend/src/test/java/com/toolworkshop/convert/FfmpegCommandTest.java`

- [ ] **Step 1: Write command tests**

Create `backend/src/test/java/com/toolworkshop/convert/FfmpegCommandTest.java`:

```java
package com.toolworkshop.convert;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FfmpegCommandTest {

    @Test
    void buildsVideoReverseCommandWithoutAudio() {
        assertThat(FfmpegConverter.videoReverseCommand(Path.of("input.mp4"), Path.of("output.mp4"), false, "medium"))
            .containsExactly("ffmpeg", "-y", "-i", "input.mp4", "-vf", "reverse", "-an", "-preset", "medium", "output.mp4");
    }

    @Test
    void buildsAudioCutCommand() {
        assertThat(FfmpegConverter.audioCutCommand(Path.of("input.mp3"), Path.of("output.mp3"), 5.0, 12.5))
            .containsExactly("ffmpeg", "-y", "-ss", "5.0", "-to", "12.5", "-i", "input.mp3", "output.mp3");
    }

    @Test
    void buildsAudioSpeedFilterChain() {
        assertThat(FfmpegConverter.audioSpeedFilter(3.0)).isEqualTo("atempo=2.0,atempo=1.5");
        assertThat(FfmpegConverter.audioSpeedFilter(0.25)).isEqualTo("atempo=0.5,atempo=0.5");
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn -q -Dtest=FfmpegCommandTest test
```

Expected: compilation fails because static command builders do not exist.

- [ ] **Step 3: Add ffmpeg command helpers**

Add public static helpers to `backend/src/main/java/com/toolworkshop/convert/FfmpegConverter.java`:

```java
public static List<String> videoReverseCommand(Path inputPath, Path outputPath, boolean keepAudio, String preset) {
    List<String> command = new ArrayList<>();
    command.add("ffmpeg");
    command.add("-y");
    command.add("-i");
    command.add(inputPath.toString());
    if (keepAudio) {
        command.add("-vf");
        command.add("reverse");
        command.add("-af");
        command.add("areverse");
    } else {
        command.add("-vf");
        command.add("reverse");
        command.add("-an");
    }
    command.add("-preset");
    command.add(preset);
    command.add(outputPath.toString());
    return command;
}

public static List<String> audioCutCommand(Path inputPath, Path outputPath, double startSeconds, double endSeconds) {
    return List.of(
        "ffmpeg",
        "-y",
        "-ss",
        String.valueOf(startSeconds),
        "-to",
        String.valueOf(endSeconds),
        "-i",
        inputPath.toString(),
        outputPath.toString()
    );
}

public static String audioSpeedFilter(double speed) {
    List<String> filters = new ArrayList<>();
    double remaining = speed;
    while (remaining > 2.0) {
        filters.add("atempo=2.0");
        remaining = remaining / 2.0;
    }
    while (remaining < 0.5) {
        filters.add("atempo=0.5");
        remaining = remaining / 0.5;
    }
    filters.add("atempo=" + trimDouble(remaining));
    return String.join(",", filters);
}

private static String trimDouble(double value) {
    String text = String.format(java.util.Locale.ROOT, "%.6f", value);
    return text.replaceAll("0+$", "").replaceAll("\\.$", "");
}
```

- [ ] **Step 4: Create audio/video converters**

Create `backend/src/main/java/com/toolworkshop/convert/VideoToolConverter.java`:

```java
package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ProcessUtil;
import com.toolworkshop.util.ZipUtil;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class VideoToolConverter {

    public void reverse(JobMeta meta, ToolParams params) throws Exception {
        Map<String, Path> entries = new LinkedHashMap<>();
        for (InputFileMeta input : meta.getInputFiles()) {
            Path output = outputPathFor(meta, input, params.getOutputFormat());
            ProcessUtil.CommandResult result = ProcessUtil.run(
                FfmpegConverter.videoReverseCommand(Path.of(input.getPath()), output, params.isKeepAudio(), "medium"),
                output.getParent(),
                Duration.ofHours(2),
                80
            );
            if (result.exitCode() != 0) {
                throw new RuntimeException("Video reverse failed: " + result.summary());
            }
            if (meta.getResultMode() == JobResultMode.ZIP) {
                entries.put(FileUtil.baseName(input.getOriginalFilename()) + "." + params.getOutputFormat(), output);
            }
        }
        if (meta.getResultMode() == JobResultMode.ZIP) {
            ZipUtil.createZip(Path.of(meta.getOutputPath()), entries);
        }
    }

    private Path outputPathFor(JobMeta meta, InputFileMeta input, String outputFormat) {
        if (meta.getResultMode() == JobResultMode.SINGLE_FILE) {
            return Path.of(meta.getOutputPath());
        }
        return Path.of(meta.getOutputPath()).getParent().resolve(FileUtil.baseName(input.getOriginalFilename()) + "." + outputFormat);
    }
}
```

Create `backend/src/main/java/com/toolworkshop/convert/AudioToolConverter.java`:

```java
package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ProcessUtil;
import com.toolworkshop.util.ZipUtil;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class AudioToolConverter {

    public void speed(JobMeta meta, ToolParams params) throws Exception {
        Map<String, Path> entries = new LinkedHashMap<>();
        for (InputFileMeta input : meta.getInputFiles()) {
            Path output = outputPathFor(meta, input, params.getOutputFormat());
            List<String> command = List.of(
                "ffmpeg", "-y", "-i", input.getPath(), "-filter:a",
                FfmpegConverter.audioSpeedFilter(params.getSpeed()), output.toString()
            );
            run(command, output, "Audio speed failed");
            if (meta.getResultMode() == JobResultMode.ZIP) {
                entries.put(FileUtil.baseName(input.getOriginalFilename()) + "." + params.getOutputFormat(), output);
            }
        }
        if (meta.getResultMode() == JobResultMode.ZIP) {
            ZipUtil.createZip(Path.of(meta.getOutputPath()), entries);
        }
    }

    public void merge(JobMeta meta, ToolParams params) throws Exception {
        Path listFile = Path.of(meta.getOutputPath()).getParent().resolve("concat-list.txt");
        List<String> lines = new ArrayList<>();
        for (InputFileMeta input : orderedInputs(meta, params)) {
            lines.add("file '" + Path.of(input.getPath()).toAbsolutePath().toString().replace("'", "'\\''") + "'");
        }
        Files.write(listFile, lines);
        List<String> command = List.of(
            "ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", listFile.toString(),
            "-c:a", codecFor(params.getOutputFormat()), Path.of(meta.getOutputPath()).toString()
        );
        run(command, Path.of(meta.getOutputPath()), "Audio merge failed");
    }

    public void cut(JobMeta meta, ToolParams params) throws Exception {
        Map<String, Path> entries = new LinkedHashMap<>();
        for (InputFileMeta input : meta.getInputFiles()) {
            Path output = outputPathFor(meta, input, params.getOutputFormat());
            run(FfmpegConverter.audioCutCommand(Path.of(input.getPath()), output, params.getStartSeconds(), params.getEndSeconds()), output, "Audio cut failed");
            if (meta.getResultMode() == JobResultMode.ZIP) {
                entries.put(FileUtil.baseName(input.getOriginalFilename()) + "." + params.getOutputFormat(), output);
            }
        }
        if (meta.getResultMode() == JobResultMode.ZIP) {
            ZipUtil.createZip(Path.of(meta.getOutputPath()), entries);
        }
    }

    private void run(List<String> command, Path output, String errorPrefix) throws Exception {
        ProcessUtil.CommandResult result = ProcessUtil.run(command, output.getParent(), Duration.ofHours(1), 80);
        if (result.exitCode() != 0) {
            throw new RuntimeException(errorPrefix + ": " + result.summary());
        }
    }

    private Path outputPathFor(JobMeta meta, InputFileMeta input, String outputFormat) {
        if (meta.getResultMode() == JobResultMode.SINGLE_FILE) {
            return Path.of(meta.getOutputPath());
        }
        return Path.of(meta.getOutputPath()).getParent().resolve(FileUtil.baseName(input.getOriginalFilename()) + "." + outputFormat);
    }

    private List<InputFileMeta> orderedInputs(JobMeta meta, ToolParams params) {
        if (params.getOrder().isEmpty()) {
            return meta.getInputFiles();
        }
        return params.getOrder().stream()
            .filter(index -> index >= 0 && index < meta.getInputFiles().size())
            .map(index -> meta.getInputFiles().get(index))
            .toList();
    }

    private String codecFor(String outputFormat) {
        return "wav".equals(outputFormat) ? "pcm_s16le" : "libmp3lame";
    }
}
```

- [ ] **Step 5: Wire converters in `ConvertService`**

Inject:

```java
private final VideoToolConverter videoToolConverter;
private final AudioToolConverter audioToolConverter;
```

Add branches before the legacy `VIDEO_CONVERT` branch:

```java
} else if (meta.getTaskType() == TaskType.VIDEO_REVERSE) {
    videoToolConverter.reverse(meta, params);
} else if (meta.getTaskType() == TaskType.AUDIO_SPEED) {
    audioToolConverter.speed(meta, params);
} else if (meta.getTaskType() == TaskType.AUDIO_MERGE) {
    audioToolConverter.merge(meta, params);
} else if (meta.getTaskType() == TaskType.AUDIO_CUT) {
    audioToolConverter.cut(meta, params);
}
```

- [ ] **Step 6: Run tests and compile**

Run:

```powershell
cd backend
mvn -q -Dtest=FfmpegCommandTest test
mvn -q -DskipTests compile
```

Expected: command tests and compile pass.

- [ ] **Step 7: Commit**

Run:

```powershell
git add backend/src/main/java/com/toolworkshop/convert backend/src/main/java/com/toolworkshop/service/ConvertService.java backend/src/test/java/com/toolworkshop/convert/FfmpegCommandTest.java
git commit -m "feat: add audio and video tool converters"
```

---

### Task 7: Frontend Tool Config and Dynamic Runner

**Files:**
- Create: `frontend/assets/js/tools-config.js`
- Create: `frontend/assets/js/run-tool.js`
- Modify: `frontend/run.html`
- Modify: `frontend/assets/css/style.css`

- [ ] **Step 1: Create shared tool config**

Create `frontend/assets/js/tools-config.js`:

```javascript
window.TW_TOOLS = [
  {
    id: "image-resize",
    task: "IMAGE_RESIZE",
    category: "图片工具",
    title: "图片修改分辨率",
    description: "在线批量修改 jpg、png、webp 图片尺寸。",
    docUrl: "/tools/image-resize.html",
    runUrl: "/run.html?tool=image-resize",
    accept: ".jpg,.jpeg,.png,.webp",
    multiple: true,
    resultType: "single-or-zip",
    color: "blue",
    fields: [
      { name: "width", label: "宽度", type: "number", min: 1, placeholder: "例如 1280" },
      { name: "height", label: "高度", type: "number", min: 1, placeholder: "例如 720" },
      { name: "keepRatio", label: "保持比例", type: "checkbox", defaultValue: true },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["jpg", "png", "webp"], defaultValue: "jpg" },
      { name: "quality", label: "图片质量", type: "number", min: 1, max: 100, defaultValue: 82 }
    ]
  },
  {
    id: "images-to-pdf",
    task: "IMAGES_TO_PDF",
    category: "图片工具",
    title: "图片转 PDF",
    description: "将多张图片按顺序合成为一个 PDF。",
    docUrl: "/tools/images-to-pdf.html",
    runUrl: "/run.html?tool=images-to-pdf",
    accept: ".jpg,.jpeg,.png,.webp",
    multiple: true,
    sortable: true,
    resultType: "pdf",
    color: "green",
    fields: [
      { name: "pageSize", label: "页面尺寸", type: "select", options: ["A4", "LETTER"], defaultValue: "A4" },
      { name: "orientation", label: "方向", type: "select", options: ["portrait", "landscape"], defaultValue: "portrait" },
      { name: "marginMm", label: "边距 mm", type: "number", min: 0, max: 50, defaultValue: 10 }
    ]
  },
  {
    id: "pdf-to-images",
    task: "PDF_TO_IMAGES",
    category: "PDF 工具",
    title: "PDF 文件页面图片化",
    description: "将 PDF 每一页导出为 PNG 图片并打包下载。",
    docUrl: "/tools/pdf-to-images.html",
    runUrl: "/run.html?tool=pdf-to-images",
    accept: ".pdf",
    multiple: true,
    resultType: "zip",
    color: "gray",
    fields: [
      { name: "dpi", label: "清晰度 DPI", type: "number", min: 72, max: 300, defaultValue: 144 },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["png"], defaultValue: "png" }
    ]
  },
  {
    id: "video-reverse",
    task: "VIDEO_REVERSE",
    category: "视频工具",
    title: "视频倒放",
    description: "将视频画面倒放，可选择是否保留倒放音频。",
    docUrl: "/tools/video-reverse.html",
    runUrl: "/run.html?tool=video-reverse",
    accept: ".mp4,.m4v,.mkv,.mov,.avi,.webm,.flv",
    multiple: true,
    resultType: "single-or-zip",
    color: "slate",
    fields: [
      { name: "keepAudio", label: "保留音频", type: "checkbox", defaultValue: false },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp4", "m4v", "mkv", "mov", "avi", "webm"], defaultValue: "mp4" },
      { name: "quality", label: "质量", type: "number", min: 1, max: 100, defaultValue: 82 }
    ]
  },
  {
    id: "audio-speed",
    task: "AUDIO_SPEED",
    category: "音频工具",
    title: "音频变速工具",
    description: "调整音频播放速度，支持批量处理。",
    docUrl: "/tools/audio-speed.html",
    runUrl: "/run.html?tool=audio-speed",
    accept: ".mp3,.wav,.m4a,.aac,.ogg,.flac",
    multiple: true,
    resultType: "single-or-zip",
    color: "cyan",
    fields: [
      { name: "speed", label: "速度倍率", type: "number", min: 0.25, max: 4, step: 0.05, defaultValue: 1.25 },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3" }
    ]
  },
  {
    id: "audio-merge",
    task: "AUDIO_MERGE",
    category: "音频工具",
    title: "音频拼接工具",
    description: "按顺序拼接多个音频文件并导出一个音频。",
    docUrl: "/tools/audio-merge.html",
    runUrl: "/run.html?tool=audio-merge",
    accept: ".mp3,.wav,.m4a,.aac,.ogg,.flac",
    multiple: true,
    sortable: true,
    minFiles: 2,
    resultType: "audio",
    color: "violet",
    fields: [
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3" }
    ]
  },
  {
    id: "audio-cut",
    task: "AUDIO_CUT",
    category: "音频工具",
    title: "音频剪切工具",
    description: "按开始时间和结束时间截取音频。",
    docUrl: "/tools/audio-cut.html",
    runUrl: "/run.html?tool=audio-cut",
    accept: ".mp3,.wav,.m4a,.aac,.ogg,.flac",
    multiple: true,
    resultType: "single-or-zip",
    color: "purple",
    fields: [
      { name: "startSeconds", label: "开始秒数", type: "number", min: 0, step: 0.1, defaultValue: 0 },
      { name: "endSeconds", label: "结束秒数", type: "number", min: 0.1, step: 0.1, defaultValue: 10 },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3" }
    ]
  }
];
```

- [ ] **Step 2: Create dynamic runner script**

Create `frontend/assets/js/run-tool.js` with these exported globals-free helpers inside an IIFE:

```javascript
(function () {
  const API_BASE = "/api";
  const tools = window.TW_TOOLS || [];
  const params = new URLSearchParams(window.location.search);
  const tool = tools.find((item) => item.id === params.get("tool")) || tools[0];
  let selectedFiles = [];
  let currentJobId = null;
  let pollTimer = null;

  const title = document.getElementById("toolRunTitle");
  const desc = document.getElementById("toolRunDesc");
  const form = document.getElementById("toolRunForm");
  const fileInput = document.getElementById("toolFiles");
  const fileList = document.getElementById("toolFileList");
  const fieldsWrap = document.getElementById("toolFields");
  const statusCard = document.getElementById("statusCard");
  const jobIdText = document.getElementById("jobIdText");
  const jobStatusText = document.getElementById("jobStatusText");
  const jobMessageText = document.getElementById("jobMessageText");
  const downloadLink = document.getElementById("downloadLink");

  if (!tool) {
    title.textContent = "未找到工具";
    desc.textContent = "请返回工具目录重新选择。";
    form.hidden = true;
    return;
  }

  title.textContent = tool.title;
  desc.textContent = tool.description;
  fileInput.accept = tool.accept;
  fileInput.multiple = Boolean(tool.multiple);
  renderFields();

  fileInput.addEventListener("change", () => {
    selectedFiles = Array.from(fileInput.files || []);
    renderFileList();
  });

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!validateBeforeSubmit()) {
      return;
    }
    const formData = new FormData();
    selectedFiles.forEach((file) => formData.append("files", file));
    formData.append("task", tool.task);
    formData.append("params", JSON.stringify(readParams()));
    await createJob(formData);
  });

  function renderFields() {
    fieldsWrap.innerHTML = "";
    tool.fields.forEach((field) => {
      const row = document.createElement("div");
      row.className = "row";
      const label = document.createElement("label");
      label.htmlFor = "field-" + field.name;
      label.textContent = field.label;
      row.appendChild(label);

      let input;
      if (field.type === "select") {
        input = document.createElement("select");
        field.options.forEach((optionValue) => {
          const option = document.createElement("option");
          option.value = optionValue;
          option.textContent = optionValue;
          option.selected = optionValue === field.defaultValue;
          input.appendChild(option);
        });
      } else {
        input = document.createElement("input");
        input.type = field.type;
        if (field.min !== undefined) input.min = field.min;
        if (field.max !== undefined) input.max = field.max;
        if (field.step !== undefined) input.step = field.step;
        if (field.placeholder) input.placeholder = field.placeholder;
        if (field.type === "checkbox") input.checked = Boolean(field.defaultValue);
        else if (field.defaultValue !== undefined) input.value = field.defaultValue;
      }
      input.id = "field-" + field.name;
      input.name = field.name;
      row.appendChild(input);
      fieldsWrap.appendChild(row);
    });
  }

  function renderFileList() {
    fileList.innerHTML = "";
    selectedFiles.forEach((file, index) => {
      const item = document.createElement("li");
      item.className = "file-list-item";
      const name = document.createElement("span");
      name.textContent = file.name;
      item.appendChild(name);
      if (tool.sortable) {
        item.appendChild(orderButton("上移", index, -1));
        item.appendChild(orderButton("下移", index, 1));
      }
      fileList.appendChild(item);
    });
  }

  function orderButton(text, index, delta) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "small-action";
    button.textContent = text;
    button.disabled = index + delta < 0 || index + delta >= selectedFiles.length;
    button.addEventListener("click", () => {
      const nextIndex = index + delta;
      const next = selectedFiles.slice();
      [next[index], next[nextIndex]] = [next[nextIndex], next[index]];
      selectedFiles = next;
      renderFileList();
    });
    return button;
  }

  function readParams() {
    const result = {};
    tool.fields.forEach((field) => {
      const input = document.getElementById("field-" + field.name);
      if (field.type === "checkbox") result[field.name] = input.checked;
      else if (field.type === "number") result[field.name] = Number(input.value);
      else result[field.name] = input.value;
    });
    if (tool.sortable) {
      result.order = selectedFiles.map((_, index) => index);
    }
    return result;
  }

  function validateBeforeSubmit() {
    if (selectedFiles.length === 0) {
      alert("请先选择文件");
      return false;
    }
    if (tool.minFiles && selectedFiles.length < tool.minFiles) {
      alert("这个工具至少需要 " + tool.minFiles + " 个文件");
      return false;
    }
    const current = readParams();
    if (tool.id === "audio-cut" && current.startSeconds >= current.endSeconds) {
      alert("开始秒数必须小于结束秒数");
      return false;
    }
    return true;
  }

  async function createJob(payload) {
    statusCard.hidden = false;
    downloadLink.hidden = true;
    jobIdText.textContent = "创建中...";
    setStatus("QUEUED", "正在上传文件");

    const resp = await fetch(API_BASE + "/jobs", { method: "POST", body: payload });
    if (!resp.ok) {
      const detail = await errorText(resp);
      setStatus("ERROR", detail);
      return;
    }
    const data = await resp.json();
    currentJobId = data.jobId;
    jobIdText.textContent = data.jobId;
    setStatus(data.status || "QUEUED", "任务已创建，等待处理");
    if (pollTimer) clearInterval(pollTimer);
    await pollJobStatus();
    pollTimer = setInterval(pollJobStatus, 2000);
  }

  async function pollJobStatus() {
    if (!currentJobId) return;
    const resp = await fetch(API_BASE + "/jobs/" + currentJobId);
    if (!resp.ok) {
      setStatus("ERROR", await errorText(resp));
      clearInterval(pollTimer);
      return;
    }
    const data = await resp.json();
    setStatus(data.status, data.message || "-");
    if (data.status === "DONE" && data.downloadUrl) {
      downloadLink.hidden = false;
      downloadLink.href = data.downloadUrl;
      clearInterval(pollTimer);
    }
    if (data.status === "ERROR") {
      clearInterval(pollTimer);
    }
  }

  function setStatus(status, message) {
    jobStatusText.textContent = status || "-";
    jobMessageText.textContent = message || "-";
  }

  async function errorText(resp) {
    try {
      const data = await resp.json();
      return data.message || data.detail || data.error || "请求失败";
    } catch (_) {
      return "请求失败 (" + resp.status + ")";
    }
  }
})();
```

- [ ] **Step 3: Replace run page body content**

In `frontend/run.html`, keep the existing head, topbar, footer, consent script, and lang switcher. Replace the old `.app-layout` content with:

```html
<div class="content run-tool-content">
  <section class="hero card">
    <h2 id="toolRunTitle">工具运行</h2>
    <p id="toolRunDesc">选择文件并设置参数后创建任务。</p>
  </section>

  <section class="tool-panel card is-visible">
    <form id="toolRunForm" class="tool-form">
      <div class="row">
        <label for="toolFiles">上传文件</label>
        <input id="toolFiles" name="files" type="file" required />
      </div>
      <ul id="toolFileList" class="file-list"></ul>
      <div id="toolFields" class="tool-fields"></div>
      <button id="toolSubmit" type="submit">创建处理任务</button>
    </form>
  </section>

  <section id="statusCard" class="card" hidden>
    <h3>任务状态</h3>
    <p><strong>Job ID:</strong> <span id="jobIdText">-</span></p>
    <p><strong>状态:</strong> <span id="jobStatusText">-</span></p>
    <p><strong>说明:</strong> <span id="jobMessageText">-</span></p>
    <a id="downloadLink" class="download-btn" hidden>下载结果</a>
  </section>
</div>
```

Load scripts at the end of body in this order:

```html
<script src="/assets/js/consent.js"></script>
<script src="/assets/js/tools-config.js"></script>
<script src="/assets/js/run-tool.js"></script>
<script src="/assets/js/lang-switcher.js"></script>
```

- [ ] **Step 4: Add runner CSS**

Append to `frontend/assets/css/style.css`:

```css
.run-tool-content {
  width: min(920px, 100%);
  margin: 24px auto 0;
  padding: 0;
}

.tool-fields {
  display: grid;
  gap: 10px;
}

.file-list {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.file-list-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  gap: 8px;
  align-items: center;
  padding: 8px 10px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.04);
}

.file-list-item span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.small-action {
  width: auto;
  padding: 5px 8px;
  font-size: 12px;
}
```

- [ ] **Step 5: Run JS syntax checks**

Run:

```powershell
node --check frontend/assets/js/tools-config.js
node --check frontend/assets/js/run-tool.js
```

Expected: both commands pass.

- [ ] **Step 6: Commit**

Run:

```powershell
git add frontend/assets/js/tools-config.js frontend/assets/js/run-tool.js frontend/run.html frontend/assets/css/style.css
git commit -m "feat: add dynamic tool runner"
```

---

### Task 8: Tool Directory and Documentation Pages

**Files:**
- Create: `frontend/assets/js/tools-page.js`
- Create: `frontend/assets/js/tool-doc.js`
- Modify: `frontend/tools.html`
- Create: seven `frontend/tools/*.html` files
- Modify: `frontend/sitemap.xml`

- [ ] **Step 1: Create tools directory renderer**

Create `frontend/assets/js/tools-page.js`:

```javascript
(function () {
  const board = document.getElementById("toolDirectory");
  const tools = window.TW_TOOLS || [];
  if (!board) return;

  const groups = tools.reduce((acc, tool) => {
    if (!acc[tool.category]) acc[tool.category] = [];
    acc[tool.category].push(tool);
    return acc;
  }, {});

  board.innerHTML = Object.entries(groups).map(([category, items]) => `
    <section class="tool-category-section">
      <div class="section-head">
        <h3>${category}</h3>
      </div>
      <div class="tool-card-grid">
        ${items.map((tool) => `
          <a class="tool-card-item" href="${tool.docUrl}">
            <span class="tool-card-icon tool-card-icon--${tool.color}">${tool.title.slice(0, 2)}</span>
            <span>
              <strong>${tool.title}</strong>
              <small>${tool.description}</small>
              <em>${tool.accept.replaceAll(",", " ")}</em>
            </span>
          </a>
        `).join("")}
      </div>
    </section>
  `).join("");
})();
```

- [ ] **Step 2: Create documentation page renderer**

Create `frontend/assets/js/tool-doc.js`:

```javascript
(function () {
  const tools = window.TW_TOOLS || [];
  const toolId = document.body.dataset.toolId;
  const tool = tools.find((item) => item.id === toolId);
  if (!tool) return;

  document.querySelectorAll("[data-tool-title]").forEach((el) => { el.textContent = tool.title; });
  document.querySelectorAll("[data-tool-desc]").forEach((el) => { el.textContent = tool.description; });
  document.querySelectorAll("[data-tool-run]").forEach((el) => { el.href = tool.runUrl; });

  const formats = document.querySelector("[data-tool-formats]");
  if (formats) {
    formats.textContent = tool.accept.replaceAll(".", "").replaceAll(",", " / ");
  }

  const params = document.querySelector("[data-tool-params]");
  if (params) {
    params.innerHTML = tool.fields.map((field) => `<li>${field.label}</li>`).join("");
  }
})();
```

- [ ] **Step 3: Replace tools directory body**

In `frontend/tools.html`, keep head, topbar, footer, consent, and lang switcher. Replace the existing support workflow card grid with:

```html
<section class="tool-board tool-board--full">
  <div class="section-head">
    <h3>全部工具</h3>
    <a href="/run.html?tool=image-resize">开始使用</a>
  </div>
  <div id="toolDirectory"></div>
</section>
```

Load scripts:

```html
<script src="/assets/js/consent.js"></script>
<script src="/assets/js/tools-config.js"></script>
<script src="/assets/js/tools-page.js"></script>
<script src="/assets/js/lang-switcher.js"></script>
```

- [ ] **Step 4: Create seven documentation pages**

For each page below, use the same body structure and set `data-tool-id`, canonical, title, and description to the mapped values:

| File | `data-tool-id` | Title |
| --- | --- | --- |
| `frontend/tools/image-resize.html` | `image-resize` | 图片修改分辨率 |
| `frontend/tools/images-to-pdf.html` | `images-to-pdf` | 图片转 PDF |
| `frontend/tools/pdf-to-images.html` | `pdf-to-images` | PDF 文件页面图片化 |
| `frontend/tools/video-reverse.html` | `video-reverse` | 视频倒放 |
| `frontend/tools/audio-speed.html` | `audio-speed` | 音频变速工具 |
| `frontend/tools/audio-merge.html` | `audio-merge` | 音频拼接工具 |
| `frontend/tools/audio-cut.html` | `audio-cut` | 音频剪切工具 |

Use this exact page structure with the mapped values:

```html
<!doctype html>
<html lang="zh-CN" data-page-type="TOOL_DOC_PAGE" data-ad-eligible="true">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>ToolWorkshop - 图片修改分辨率</title>
    <meta name="description" content="图片修改分辨率工具说明，支持在线上传、设置参数、创建任务并下载结果。" />
    <link rel="canonical" href="https://toolworkshop.net/tools/image-resize.html" />
    <link rel="icon" type="image/svg+xml" href="/assets/favicon.svg?v=1" />
    <link rel="stylesheet" href="/assets/css/style.css?v=9" />
  </head>
  <body data-tool-id="image-resize">
    <div class="global-lang-switch" data-global-lang-switch aria-label="语言">
      <button class="global-lang-switch__btn" type="button" data-lang-choice="zh">中</button>
    </div>
    <main class="marketing-page toolsite-page">
      <header class="topbar">
        <div class="topbar-brand">
          <div class="brand-logo">TW</div>
          <div>
            <h1>工具说明</h1>
            <p>中文工具文档</p>
          </div>
        </div>
        <nav class="topnav">
          <a href="/">首页</a>
          <a class="is-active" href="/tools.html">工具</a>
          <a href="/run.html?tool=image-resize">开始转换</a>
          <a href="/result.html">结果规则</a>
        </nav>
      </header>

      <section class="hub-hero toolsite-hero">
        <h2 data-tool-title>图片修改分辨率</h2>
        <p data-tool-desc>在线上传文件、设置参数并下载处理结果。</p>
        <div class="cta-row">
          <a class="primary-link" href="/run.html?tool=image-resize" data-tool-run>开始使用</a>
          <a class="ghost-link" href="/tools.html">返回工具目录</a>
        </div>
      </section>

      <section class="tool-board tool-board--full">
        <div class="content-grid">
          <article class="content-card">
            <h3>支持格式</h3>
            <p data-tool-formats>jpg / png / webp</p>
          </article>
          <article class="content-card">
            <h3>参数说明</h3>
            <ul class="link-list" data-tool-params></ul>
          </article>
          <article class="content-card">
            <h3>隐私提示</h3>
            <p>上传文件仅用于本次任务处理，结果文件会按临时文件规则自动清理。</p>
          </article>
        </div>
      </section>

      <section class="card flow-card">
        <div class="section-head">
          <h3>使用步骤</h3>
          <a href="/run.html?tool=image-resize" data-tool-run>开始使用</a>
        </div>
        <ol class="guide-list">
          <li>选择文件并确认格式符合当前工具要求。</li>
          <li>设置需要的处理参数。</li>
          <li>创建任务并等待状态完成。</li>
          <li>及时下载结果文件。</li>
        </ol>
      </section>

      <footer class="site-footer">
        <a href="/tools.html">工具</a>
        <a href="/result.html">结果规则</a>
        <a href="/privacy-zh.html">隐私政策</a>
        <a href="/terms-zh.html">服务条款</a>
        <a href="/cookies-zh.html">Cookie 政策</a>
        <button class="link-btn" type="button" data-open-cookie-settings>Cookie 设置</button>
      </footer>
    </main>
    <script src="/assets/js/consent.js"></script>
    <script src="/assets/js/tools-config.js"></script>
    <script src="/assets/js/tool-doc.js"></script>
    <script src="/assets/js/lang-switcher.js"></script>
  </body>
</html>
```

- [ ] **Step 5: Update sitemap**

Add these URLs to `frontend/sitemap.xml`:

```xml
  <url>
    <loc>https://toolworkshop.net/tools/image-resize.html</loc>
  </url>
  <url>
    <loc>https://toolworkshop.net/tools/images-to-pdf.html</loc>
  </url>
  <url>
    <loc>https://toolworkshop.net/tools/pdf-to-images.html</loc>
  </url>
  <url>
    <loc>https://toolworkshop.net/tools/video-reverse.html</loc>
  </url>
  <url>
    <loc>https://toolworkshop.net/tools/audio-speed.html</loc>
  </url>
  <url>
    <loc>https://toolworkshop.net/tools/audio-merge.html</loc>
  </url>
  <url>
    <loc>https://toolworkshop.net/tools/audio-cut.html</loc>
  </url>
```

- [ ] **Step 6: Run JS syntax checks**

Run:

```powershell
node --check frontend/assets/js/tools-page.js
node --check frontend/assets/js/tool-doc.js
```

Expected: both commands pass.

- [ ] **Step 7: Commit**

Run:

```powershell
git add frontend/tools.html frontend/tools frontend/assets/js/tools-page.js frontend/assets/js/tool-doc.js frontend/sitemap.xml
git commit -m "feat: add tool directory and docs"
```

---

### Task 9: End-to-End Verification and Deployment Prep

**Files:**
- Modify only if verification reveals defects in files touched by Tasks 1-8.

- [ ] **Step 1: Run backend tests**

Run:

```powershell
cd backend
mvn -q test
```

Expected: all tests pass.

- [ ] **Step 2: Run backend package**

Run:

```powershell
cd backend
mvn -q -DskipTests package
```

Expected: package succeeds and writes `backend/target/toolworkshop-backend-0.1.0.jar`.

- [ ] **Step 3: Run frontend syntax checks**

Run:

```powershell
node --check frontend/assets/js/tools-config.js
node --check frontend/assets/js/run-tool.js
node --check frontend/assets/js/tools-page.js
node --check frontend/assets/js/tool-doc.js
node --check frontend/assets/js/consent.js
```

Expected: all commands pass.

- [ ] **Step 4: Run Docker config check**

Run:

```powershell
docker compose config
```

Expected: config renders without errors.

- [ ] **Step 5: Build backend image**

Run:

```powershell
docker compose build backend
```

Expected: image builds with PDFBox dependency included by Maven and ffmpeg still installed in runtime image.

- [ ] **Step 6: Start stack**

Run:

```powershell
docker compose up -d --build
```

Expected: backend and caddy containers are running.

- [ ] **Step 7: Smoke test static pages**

Run:

```powershell
curl.exe -I http://127.0.0.1/tools.html
curl.exe -I http://127.0.0.1/tools/image-resize.html
curl.exe -I http://127.0.0.1/run.html?tool=image-resize
```

Expected: each returns `HTTP/1.1 200 OK`.

- [ ] **Step 8: Smoke test API validation**

Run:

```powershell
curl.exe -i -X POST http://127.0.0.1/api/jobs
```

Expected: `400` response with a missing-file or missing-task validation message.

- [ ] **Step 9: Browser QA**

Open:

```powershell
Start-Process http://127.0.0.1/tools.html
```

Manual checks:

- `tools.html` shows seven tools grouped by category.
- Each tool card opens its Chinese documentation page.
- Each documentation page has a working “开始使用” link.
- `run.html?tool=image-resize` renders file upload and image parameters.
- `run.html?tool=audio-merge` renders file ordering buttons.
- `run.html?tool=audio-cut` rejects start time greater than or equal to end time before upload.
- Mobile viewport does not overflow horizontally.
- `TOOL_RUN_PAGE` pages do not load ad script through consent logic.

- [ ] **Step 10: Final commit**

If verification required fixes, commit them:

```powershell
git add backend frontend
git commit -m "fix: finalize new tools verification"
```

If no files changed after verification, do not create an empty commit.

- [ ] **Step 11: Push**

Run:

```powershell
git push origin main
```

Expected: push succeeds.

---

## Self-Review Notes

Spec coverage:

- Seven first-batch tools are covered in Tasks 1, 5, 6, 7, and 8.
- Multi-file upload and zip outputs are covered in Tasks 2, 3, and 4.
- Independent Chinese documentation pages are covered in Task 8.
- Existing job status, TTL, token download, and cleanup are preserved by extending `JobService` and `JobController` rather than replacing endpoint contracts.
- Ad compliance is preserved by keeping tool docs as `TOOL_DOC_PAGE` and run page as `TOOL_RUN_PAGE`.
- Verification and deployment checks are covered in Task 9.

Placeholder scan:

- The plan has been checked for unresolved placeholder markers and none remain.

Type consistency:

- `ToolParams`, `InputFileMeta`, `JobResultMode`, and new `TaskType` names are used consistently across tests, service code, controller code, converters, and frontend task IDs.
