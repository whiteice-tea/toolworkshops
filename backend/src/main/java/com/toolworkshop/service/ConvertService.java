package com.toolworkshop.service;

import com.toolworkshop.convert.FfmpegConverter;
import com.toolworkshop.convert.OfficeConverter;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.TaskType;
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
    private final Executor executor;

    public ConvertService(
        JobService jobService,
        OfficeConverter officeConverter,
        FfmpegConverter ffmpegConverter,
        @Qualifier("convertExecutor") Executor executor
    ) {
        this.jobService = jobService;
        this.officeConverter = officeConverter;
        this.ffmpegConverter = ffmpegConverter;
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
}
