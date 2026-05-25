package com.toolworkshop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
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
import java.util.List;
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
        String jobId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Path jobDir = getJobDir(jobId);

        try {
            FileUtil.ensureDirectory(jobDir);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create job directory", e);
        }

        String safeInputName = FileUtil.sanitizeFileName(originalFilename);
        String baseName = FileUtil.baseName(safeInputName);
        String outputExt = resolveOutputExtension(taskType, targetFormat);

        JobMeta meta = new JobMeta();
        meta.setJobId(jobId);
        meta.setTaskType(taskType);
        meta.setTargetFormat(targetFormat);
        meta.setQuality(quality);
        meta.setStatus(JobStatus.QUEUED);
        meta.setMessage("Job queued");
        meta.setToken(UUID.randomUUID().toString().replace("-", ""));
        meta.setInputFilename(safeInputName);
        meta.setInputPath(jobDir.resolve("input" + inputExt).toString());
        meta.setOutputPath(jobDir.resolve("output." + outputExt).toString());
        meta.setOutputFilename(baseName + "." + outputExt);
        meta.setCreatedAt(now);
        meta.setLastAccessAt(now);
        meta.setExpiresAt(now.plusSeconds(ttlSeconds));

        writeMeta(meta);
        return meta;
    }

    public void saveUploadedFile(JobMeta meta, MultipartFile multipartFile) {
        try {
            Files.copy(multipartFile.getInputStream(), Path.of(meta.getInputPath()), StandardCopyOption.REPLACE_EXISTING);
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

    private String resolveOutputExtension(TaskType taskType, VideoTargetFormat targetFormat) {
        return switch (taskType) {
            case DOC_TO_PDF -> "pdf";
            case PDF_TO_DOCX -> "docx";
            case VIDEO_CONVERT -> {
                if (targetFormat == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "targetFormat is required for VIDEO_CONVERT");
                }
                yield targetFormat.extension();
            }
        };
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
