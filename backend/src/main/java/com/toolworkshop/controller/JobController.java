package com.toolworkshop.controller;

import com.toolworkshop.model.CreateJobResponse;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.JobStatusResponse;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.VideoTargetFormat;
import com.toolworkshop.service.ConvertService;
import com.toolworkshop.service.JobService;
import com.toolworkshop.util.FileUtil;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@RestController
@RequestMapping({"/jobs", "/api/jobs"})
public class JobController {

    private static final Set<String> DOC_INPUTS = Set.of(".doc", ".docx");
    private static final Set<String> PDF_INPUTS = Set.of(".pdf");
    private static final Set<String> VIDEO_INPUTS = Set.of(".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv");

    private final JobService jobService;
    private final ConvertService convertService;

    public JobController(JobService jobService, ConvertService convertService) {
        this.jobService = jobService;
        this.convertService = convertService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CreateJobResponse createJob(
        @RequestParam("file") MultipartFile file,
        @RequestParam("task") String taskRaw,
        @RequestParam(value = "targetFormat", required = false) String targetFormatRaw,
        @RequestParam(value = "quality", required = false) String qualityRaw
    ) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is required");
        }

        TaskType taskType;
        VideoTargetFormat targetFormat = null;
        QualityPreset quality;

        try {
            taskType = TaskType.fromString(taskRaw);
            quality = QualityPreset.fromStringOrDefault(qualityRaw);
            if (taskType == TaskType.VIDEO_CONVERT) {
                targetFormat = VideoTargetFormat.fromString(targetFormatRaw);
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }

        String originalName = FileUtil.sanitizeFileName(file.getOriginalFilename());
        String extension = FileUtil.extensionLower(originalName);

        validateInputExtension(taskType, extension);

        JobMeta meta = jobService.createJob(originalName, extension, taskType, targetFormat, quality);
        jobService.saveUploadedFile(meta, file);
        convertService.submit(meta);

        return new CreateJobResponse(meta.getJobId(), JobStatus.QUEUED, jobService.getTtlSeconds());
    }

    @GetMapping("/{jobId}")
    public JobStatusResponse getStatus(@PathVariable String jobId) {
        JobMeta meta = jobService.getAndTouchOrThrow(jobId);
        String downloadUrl = null;

        if (meta.getStatus() == JobStatus.DONE) {
            downloadUrl = "/api/jobs/" + meta.getJobId() + "/download?token=" + meta.getToken();
        }

        return new JobStatusResponse(
            meta.getJobId(),
            meta.getStatus(),
            meta.getMessage(),
            meta.getExpiresAt(),
            downloadUrl
        );
    }

    @GetMapping("/{jobId}/download")
    public ResponseEntity<InputStreamResource> download(
        @PathVariable String jobId,
        @RequestParam("token") String token
    ) {
        JobMeta meta = jobService.getJobOrThrow(jobId);

        if (token == null || !token.equals(meta.getToken())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid token");
        }

        if (meta.getStatus() != JobStatus.DONE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Job is not done yet");
        }

        Path outputPath = Path.of(meta.getOutputPath());
        if (!Files.exists(outputPath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Output file not found");
        }

        jobService.touch(meta);

        try {
            InputStreamResource resource = new InputStreamResource(Files.newInputStream(outputPath));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentDisposition(ContentDisposition.attachment().filename(meta.getOutputFilename()).build());

            return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read output file", e);
        }
    }

    private void validateInputExtension(TaskType taskType, String extension) {
        boolean ok = switch (taskType) {
            case DOC_TO_PDF -> FileUtil.isAllowedExtension(extension, DOC_INPUTS);
            case PDF_TO_DOCX -> FileUtil.isAllowedExtension(extension, PDF_INPUTS);
            case VIDEO_CONVERT -> FileUtil.isAllowedExtension(extension, VIDEO_INPUTS);
        };

        if (!ok) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported input extension for task");
        }
    }
}
