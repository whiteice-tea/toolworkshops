package com.toolworkshop.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toolworkshop.model.CreateJobResponse;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.JobStatusResponse;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping({"/jobs", "/api/jobs"})
public class JobController {

    private final JobService jobService;
    private final ConvertService convertService;
    private final ObjectMapper objectMapper;

    public JobController(JobService jobService, ConvertService convertService, ObjectMapper objectMapper) {
        this.jobService = jobService;
        this.convertService = convertService;
        this.objectMapper = objectMapper;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CreateJobResponse createJob(
        @RequestParam(value = "files", required = false) List<MultipartFile> files,
        @RequestParam(value = "file", required = false) MultipartFile file,
        @RequestParam("task") String taskRaw,
        @RequestParam(value = "targetFormat", required = false) String targetFormatRaw,
        @RequestParam(value = "quality", required = false) String qualityRaw,
        @RequestParam(value = "params", required = false) String paramsRaw
    ) {
        List<MultipartFile> uploads = normalizeUploads(files, file);

        TaskType taskType;
        VideoTargetFormat targetFormat = null;
        QualityPreset quality;
        ToolParams params;

        try {
            taskType = TaskType.fromString(taskRaw);
            quality = QualityPreset.fromStringOrDefault(qualityRaw);
            if (taskType == TaskType.VIDEO_CONVERT) {
                targetFormat = VideoTargetFormat.fromString(targetFormatRaw);
            }
            params = ToolParams.fromJson(objectMapper, taskType, paramsRaw);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "params must be valid JSON", e);
        }

        validateUploads(taskType, uploads);

        JobMeta meta;
        if (taskType == TaskType.VIDEO_CONVERT) {
            MultipartFile upload = uploads.get(0);
            String originalName = FileUtil.sanitizeFileName(upload.getOriginalFilename());
            String extension = FileUtil.extensionLower(originalName);
            meta = jobService.createJob(originalName, extension, taskType, targetFormat, quality);
            jobService.saveUploadedFile(meta, upload);
        } else {
            JobResultMode resultMode = taskType.defaultResultMode();
            meta = jobService.createJob(taskType, uploads, params, resultMode);
        }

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

    private List<MultipartFile> normalizeUploads(List<MultipartFile> files, MultipartFile file) {
        List<MultipartFile> uploads = new ArrayList<>();
        if (files != null) {
            files.stream()
                .filter(candidate -> candidate != null && !candidate.isEmpty())
                .forEach(uploads::add);
        }
        if (uploads.isEmpty() && file != null && !file.isEmpty()) {
            uploads.add(file);
        }
        if (uploads.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one input file is required");
        }
        return List.copyOf(uploads);
    }

    private void validateUploads(TaskType taskType, List<MultipartFile> uploads) {
        int fileCount = uploads.size();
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

        Set<String> allowedExtensions = Set.copyOf(taskType.allowedInputExtensions());
        for (MultipartFile upload : uploads) {
            String originalName = FileUtil.sanitizeFileName(upload.getOriginalFilename());
            String extension = FileUtil.extensionLower(originalName);
            if (!FileUtil.isAllowedExtension(extension, allowedExtensions)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported input extension for " + taskType + ": " + extension
                );
            }
        }
    }
}
