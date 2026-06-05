package com.toolworkshop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.model.VideoTargetFormat;
import com.toolworkshop.util.FileUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class JobService {

    private final ObjectMapper objectMapper;
    private final Path jobsRoot;
    private final long ttlSeconds;

    private final Object lock = new Object();

    public JobService(
        ObjectMapper objectMapper,
        @Value("${app.jobs-root:/tmp/toolworkshop/jobs}") String jobsRoot,
        @Value("${app.job-ttl-seconds:600}") long ttlSeconds
    ) {
        this.objectMapper = objectMapper;
        this.jobsRoot = Path.of(jobsRoot);
        this.ttlSeconds = ttlSeconds;
        try {
            FileUtil.ensureDirectory(this.jobsRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialize jobs root: " + this.jobsRoot, e);
        }
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }

    public JobMeta createJob(String originalFilename, String inputExt, TaskType taskType,
                             VideoTargetFormat targetFormat, QualityPreset quality) {
        JobMeta meta = createJob(List.of(originalFilename), taskType, targetFormat, quality, Map.of());
        Path jobDir = getJobDir(meta.getJobId());
        String safeInputName = FileUtil.sanitizeFileName(originalFilename);
        String baseName = FileUtil.baseName(safeInputName);
        String outputExt = resolveLegacyOutputExtension(taskType, targetFormat);

        InputFileMeta inputFile = meta.getInputFiles().get(0);
        inputFile.setOriginalFilename(safeInputName);
        meta.setOutputPath(safeJobPath(jobDir, "output." + outputExt).toString());
        meta.setOutputFilename(baseName + "." + outputExt);
        writeMeta(meta);
        return meta;
    }

    public JobMeta createJob(List<String> originalFilenames, TaskType taskType,
                             VideoTargetFormat targetFormat, QualityPreset quality,
                             Map<String, Object> params) {
        return createJob(originalFilenames, taskType, targetFormat, quality, params, null, null);
    }

    public JobMeta createJob(TaskType taskType, List<? extends MultipartFile> multipartFiles,
                             ToolParams params, JobResultMode resultMode) {
        if (multipartFiles == null || multipartFiles.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one input file is required");
        }

        List<String> originalFilenames = multipartFiles.stream()
            .map(MultipartFile::getOriginalFilename)
            .toList();
        validateInputs(originalFilenames, taskType);

        Map<String, Object> paramsMap = params == null ? Map.of() : params.asMap();
        JobMeta meta = createJob(
            originalFilenames,
            taskType,
            null,
            QualityPreset.MEDIUM,
            paramsMap,
            resultMode,
            multipartFiles
        );
        return saveUploadedFiles(meta, multipartFiles);
    }

    private JobMeta createJob(List<String> originalFilenames, TaskType taskType,
                              VideoTargetFormat targetFormat, QualityPreset quality,
                              Map<String, Object> params, JobResultMode requestedResultMode,
                              List<? extends MultipartFile> multipartFiles) {
        if (originalFilenames == null || originalFilenames.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one input file is required");
        }
        validateInputs(originalFilenames, taskType);

        String jobId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Path jobDir = getJobDir(jobId);

        try {
            FileUtil.ensureDirectory(jobDir);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create job directory", e);
        }

        String firstSafeInputName = FileUtil.sanitizeFileName(originalFilenames.get(0));
        String baseName = FileUtil.baseName(firstSafeInputName);
        JobResultMode resultMode = requestedResultMode == null
            ? resolveResultMode(taskType, originalFilenames.size())
            : requestedResultMode;
        String outputExt = resolveOutputExtension(taskType, targetFormat, resultMode, params);

        JobMeta meta = new JobMeta();
        meta.setJobId(jobId);
        meta.setTaskType(taskType);
        meta.setTargetFormat(targetFormat);
        meta.setQuality(quality);
        meta.setStatus(JobStatus.QUEUED);
        meta.setMessage("Job queued");
        meta.setToken(UUID.randomUUID().toString().replace("-", ""));
        meta.setInputFiles(buildInputFiles(jobDir, originalFilenames, multipartFiles));
        meta.setParams(params == null ? new LinkedHashMap<>() : new LinkedHashMap<>(params));
        meta.setResultMode(resultMode);
        meta.setOutputPath(safeJobPath(jobDir, "output." + outputExt).toString());
        meta.setOutputFilename(baseName + "." + outputExt);
        meta.setCreatedAt(now);
        meta.setLastAccessAt(now);
        meta.setExpiresAt(now.plusSeconds(ttlSeconds));

        writeMeta(meta);
        return meta;
    }

    public void saveUploadedFile(JobMeta meta, MultipartFile multipartFile) {
        saveUploadedFiles(meta, List.of(multipartFile));
    }

    public JobMeta saveUploadedFiles(JobMeta meta, List<? extends MultipartFile> multipartFiles) {
        if (multipartFiles == null || multipartFiles.size() != meta.getInputFiles().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file count does not match job metadata");
        }

        try {
            for (int i = 0; i < multipartFiles.size(); i++) {
                MultipartFile multipartFile = multipartFiles.get(i);
                InputFileMeta inputFile = meta.getInputFiles().get(i);
                Path destination = Path.of(inputFile.getPath());
                Path jobDir = getJobDir(meta.getJobId()).toAbsolutePath().normalize();
                if (!destination.toAbsolutePath().normalize().startsWith(jobDir)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Input path is outside the job directory");
                }
                Files.copy(multipartFile.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
                inputFile.setSizeBytes(multipartFile.getSize());
                inputFile.setContentType(multipartFile.getContentType());
            }
            writeMeta(meta);
            return meta;
        } catch (IOException e) {
            deleteJob(meta.getJobId());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save uploaded file", e);
        }
    }

    public JobMeta getAndTouchOrThrow(String rawJobId) {
        String jobId = normalizeJobId(rawJobId);
        JobMeta meta = getJobOrThrow(jobId);
        touch(meta);
        return getJobOrThrow(jobId);
    }

    public JobMeta getJobOrThrow(String rawJobId) {
        String jobId = normalizeJobId(rawJobId);
        JobMeta meta = readMeta(jobId);
        if (meta == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found");
        }
        if (isExpired(meta, Instant.now())) {
            deleteJob(jobId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job expired and deleted");
        }
        return meta;
    }

    public JobMeta readMeta(String rawJobId) {
        String jobId = normalizeJobId(rawJobId);
        synchronized (lock) {
            return readMetaUnsafe(jobId);
        }
    }

    public JobMeta readMetaFromPath(Path metaPath) {
        synchronized (lock) {
            try {
                return objectMapper.readValue(metaPath.toFile(), JobMeta.class);
            } catch (Exception e) {
                return null;
            }
        }
    }

    public void touch(JobMeta meta) {
        synchronized (lock) {
            JobMeta current = readMetaUnsafe(meta.getJobId());
            if (current == null) {
                return;
            }
            Instant now = Instant.now();
            current.setLastAccessAt(now);
            current.setExpiresAt(now.plusSeconds(ttlSeconds));
            writeMetaUnsafe(current);
        }
    }

    public void updateStatus(String rawJobId, JobStatus status, String message) {
        String jobId = normalizeJobId(rawJobId);
        synchronized (lock) {
            JobMeta meta = readMetaUnsafe(jobId);
            if (meta == null) {
                return;
            }
            meta.setStatus(status);
            meta.setMessage(message);
            meta.setExpiresAt(Instant.now().plusSeconds(ttlSeconds));
            writeMetaUnsafe(meta);
        }
    }

    public boolean isExpired(JobMeta meta, Instant now) {
        Instant createdAt = meta.getCreatedAt();
        Instant lastAccessAt = meta.getLastAccessAt();
        if (createdAt == null && lastAccessAt == null) {
            return true;
        }

        boolean byLastAccess = lastAccessAt != null && now.isAfter(lastAccessAt.plusSeconds(ttlSeconds));
        boolean byCreated = createdAt != null && now.isAfter(createdAt.plusSeconds(ttlSeconds));

        return byLastAccess || byCreated;
    }

    public List<Path> listMetaFiles() {
        List<Path> metaFiles = new ArrayList<>();
        if (!Files.exists(jobsRoot)) {
            return metaFiles;
        }

        try (var stream = Files.list(jobsRoot)) {
            stream.filter(Files::isDirectory)
                .forEach(jobDir -> {
                    Path meta = jobDir.resolve("meta.json");
                    if (Files.exists(meta)) {
                        metaFiles.add(meta);
                    }
                });
        } catch (IOException ignored) {
            // best effort
        }

        return metaFiles;
    }

    public void deleteJob(String rawJobId) {
        String jobId;
        try {
            jobId = normalizeJobId(rawJobId);
        } catch (ResponseStatusException ignored) {
            return;
        }
        FileUtil.deleteRecursively(getJobDir(jobId));
    }

    public void deleteJobByDirectory(Path jobDir) {
        FileUtil.deleteRecursively(jobDir);
    }

    public Path getJobDir(String jobId) {
        return jobsRoot.resolve(jobId);
    }

    public Path getMetaPath(String jobId) {
        return getJobDir(jobId).resolve("meta.json");
    }

    private String normalizeJobId(String rawJobId) {
        try {
            return UUID.fromString(rawJobId).toString();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid jobId");
        }
    }

    private List<InputFileMeta> buildInputFiles(Path jobDir, List<String> originalFilenames,
                                                List<? extends MultipartFile> multipartFiles) {
        List<InputFileMeta> inputFiles = new ArrayList<>();
        for (int i = 0; i < originalFilenames.size(); i++) {
            String originalFilename = originalFilenames.get(i);
            String sanitizedFilename = FileUtil.sanitizeFileName(originalFilename);
            String extension = FileUtil.extensionLower(sanitizedFilename);
            String storedFilename = String.format("input-%03d%s", i + 1, extension);
            InputFileMeta inputFile = new InputFileMeta();
            inputFile.setOriginalFilename(originalFilename);
            inputFile.setSanitizedFilename(sanitizedFilename);
            inputFile.setStoredFilename(storedFilename);
            inputFile.setExtension(extension);
            inputFile.setRelativePath(storedFilename);
            inputFile.setPath(safeJobPath(jobDir, storedFilename).toString());
            inputFile.setOrderIndex(i);
            if (multipartFiles == null) {
                inputFile.setSizeBytes(0);
            } else {
                MultipartFile multipartFile = multipartFiles.get(i);
                inputFile.setSizeBytes(multipartFile.getSize());
                inputFile.setContentType(multipartFile.getContentType());
            }
            inputFiles.add(inputFile);
        }
        return inputFiles;
    }

    private void validateInputs(List<String> originalFilenames, TaskType taskType) {
        if (taskType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "taskType is required");
        }

        int fileCount = originalFilenames.size();
        if (fileCount < taskType.minFiles()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Too few input files for " + taskType + ": minimum is " + taskType.minFiles()
            );
        }
        if (fileCount > taskType.maxFiles()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Too many input files for " + taskType + ": maximum is " + taskType.maxFiles()
            );
        }

        for (String originalFilename : originalFilenames) {
            String safeFilename = FileUtil.sanitizeFileName(originalFilename);
            String extension = FileUtil.extensionLower(safeFilename);
            if (!taskType.allowedInputExtensions().contains(extension)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported input extension for " + taskType + ": " + extension
                );
            }
        }
    }

    private Path safeJobPath(Path jobDir, String filename) {
        Path normalizedJobDir = jobDir.toAbsolutePath().normalize();
        Path path = normalizedJobDir.resolve(filename).normalize();
        if (!path.startsWith(normalizedJobDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File path is outside the job directory");
        }
        return path;
    }

    private JobResultMode resolveResultMode(TaskType taskType, int fileCount) {
        if (fileCount == 1 && (taskType == TaskType.IMAGE_RESIZE
            || taskType == TaskType.VIDEO_REVERSE
            || taskType == TaskType.AUDIO_SPEED
            || taskType == TaskType.AUDIO_CUT)) {
            return JobResultMode.SINGLE_FILE;
        }
        return taskType.defaultResultMode();
    }

    private String resolveOutputExtension(TaskType taskType, VideoTargetFormat targetFormat,
                                          JobResultMode resultMode, Map<String, Object> params) {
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
            case IMAGE_RESIZE -> outputFormat(params, "png");
            case IMAGES_TO_PDF -> "pdf";
            case PDF_TO_IMAGES -> "zip";
            case VIDEO_REVERSE -> outputFormat(params, "mp4");
            case AUDIO_SPEED, AUDIO_MERGE, AUDIO_CUT -> outputFormat(params, "mp3");
        };
    }

    private String resolveLegacyOutputExtension(TaskType taskType, VideoTargetFormat targetFormat) {
        return switch (taskType) {
            case DOC_TO_PDF -> "pdf";
            case PDF_TO_DOCX -> "docx";
            case VIDEO_CONVERT -> {
                if (targetFormat == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "targetFormat is required for VIDEO_CONVERT");
                }
                yield targetFormat.extension();
            }
            case IMAGE_RESIZE -> "png";
            case IMAGES_TO_PDF -> "pdf";
            case PDF_TO_IMAGES -> "zip";
            case VIDEO_REVERSE -> "mp4";
            case AUDIO_SPEED, AUDIO_MERGE, AUDIO_CUT -> "mp3";
        };
    }

    private String outputFormat(Map<String, Object> params, String defaultExtension) {
        if (params == null) {
            return defaultExtension;
        }
        Object raw = params.get("outputFormat");
        if (!(raw instanceof String format) || format.isBlank()) {
            return defaultExtension;
        }
        return format.trim().toLowerCase().replaceFirst("^\\.", "");
    }

    private void writeMeta(JobMeta meta) {
        synchronized (lock) {
            writeMetaUnsafe(meta);
        }
    }

    private void writeMetaUnsafe(JobMeta meta) {
        Path metaPath = getMetaPath(meta.getJobId());
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(metaPath.toFile(), meta);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to write job metadata", e);
        }
    }

    private JobMeta readMetaUnsafe(String jobId) {
        Path metaPath = getMetaPath(jobId);
        if (!Files.exists(metaPath)) {
            return null;
        }
        try {
            return objectMapper.readValue(metaPath.toFile(), JobMeta.class);
        } catch (IOException e) {
            return null;
        }
    }
}
