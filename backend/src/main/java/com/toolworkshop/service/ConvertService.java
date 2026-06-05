package com.toolworkshop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toolworkshop.convert.AudioToolConverter;
import com.toolworkshop.convert.FfmpegConverter;
import com.toolworkshop.convert.ImageConverter;
import com.toolworkshop.convert.OfficeConverter;
import com.toolworkshop.convert.PdfConverter;
import com.toolworkshop.convert.VideoToolConverter;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class ConvertService {

    private final JobService jobService;
    private final OfficeConverter officeConverter;
    private final FfmpegConverter ffmpegConverter;
    private final ImageConverter imageConverter;
    private final PdfConverter pdfConverter;
    private final VideoToolConverter videoToolConverter;
    private final AudioToolConverter audioToolConverter;
    private final ObjectMapper objectMapper;
    private final Executor executor;

    public ConvertService(
        JobService jobService,
        OfficeConverter officeConverter,
        FfmpegConverter ffmpegConverter,
        ImageConverter imageConverter,
        PdfConverter pdfConverter,
        VideoToolConverter videoToolConverter,
        AudioToolConverter audioToolConverter,
        ObjectMapper objectMapper,
        @Qualifier("convertExecutor") Executor executor
    ) {
        this.jobService = jobService;
        this.officeConverter = officeConverter;
        this.ffmpegConverter = ffmpegConverter;
        this.imageConverter = imageConverter;
        this.pdfConverter = pdfConverter;
        this.videoToolConverter = videoToolConverter;
        this.audioToolConverter = audioToolConverter;
        this.objectMapper = objectMapper;
        this.executor = executor;
    }

    public void submit(JobMeta meta) {
        CompletableFuture.runAsync(() -> runConversion(meta.getJobId()), executor);
    }

    private void runConversion(String jobId) {
        JobMeta meta = jobService.readMeta(jobId);
        if (meta == null) {
            return;
        }

        try {
            jobService.updateStatus(jobId, JobStatus.PROCESSING, "Conversion in progress");
            meta = jobService.readMeta(jobId);
            if (meta == null) {
                return;
            }

            Path inputPath = Path.of(meta.getInputPath());
            Path outputPath = Path.of(meta.getOutputPath());

            if (meta.getTaskType() == TaskType.DOC_TO_PDF) {
                officeConverter.convertDocToPdf(inputPath, outputPath);
            } else if (meta.getTaskType() == TaskType.PDF_TO_DOCX) {
                officeConverter.convertPdfToDocx(inputPath, outputPath);
            } else if (meta.getTaskType() == TaskType.IMAGE_RESIZE) {
                imageConverter.resize(meta, toolParams(meta));
            } else if (meta.getTaskType() == TaskType.IMAGES_TO_PDF) {
                imageConverter.imagesToPdf(meta, toolParams(meta));
            } else if (meta.getTaskType() == TaskType.PDF_TO_IMAGES) {
                pdfConverter.pdfToImages(meta, toolParams(meta));
            } else if (meta.getTaskType() == TaskType.VIDEO_REVERSE) {
                videoToolConverter.reverse(meta, toolParams(meta));
            } else if (meta.getTaskType() == TaskType.AUDIO_SPEED) {
                audioToolConverter.speed(meta, toolParams(meta));
            } else if (meta.getTaskType() == TaskType.AUDIO_MERGE) {
                audioToolConverter.merge(meta, toolParams(meta));
            } else if (meta.getTaskType() == TaskType.AUDIO_CUT) {
                audioToolConverter.cut(meta, toolParams(meta));
            } else {
                ffmpegConverter.convert(inputPath, outputPath, meta.getTargetFormat(), meta.getQuality());
            }

            jobService.updateStatus(jobId, JobStatus.DONE, "Conversion completed");
        } catch (Exception ex) {
            jobService.updateStatus(jobId, JobStatus.ERROR, shortMessage(ex));
        }
    }

    private String shortMessage(Exception ex) {
        String raw = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        if (raw.length() <= 500) {
            return raw;
        }
        return raw.substring(0, 500) + "...";
    }

    private ToolParams toolParams(JobMeta meta) throws Exception {
        return ToolParams.fromJson(objectMapper, meta.getTaskType(), objectMapper.writeValueAsString(meta.getParams()));
    }
}
