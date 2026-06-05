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
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConvertServiceTest {

    @Test
    void dispatchesImageResizeWithParamsRebuiltFromMetadata() throws Exception {
        JobService jobService = mock(JobService.class);
        OfficeConverter officeConverter = mock(OfficeConverter.class);
        FfmpegConverter ffmpegConverter = mock(FfmpegConverter.class);
        ImageConverter imageConverter = mock(ImageConverter.class);
        PdfConverter pdfConverter = mock(PdfConverter.class);
        VideoToolConverter videoToolConverter = mock(VideoToolConverter.class);
        AudioToolConverter audioToolConverter = mock(AudioToolConverter.class);
        Executor directExecutor = Runnable::run;
        ConvertService service = new ConvertService(
            jobService,
            officeConverter,
            ffmpegConverter,
            imageConverter,
            pdfConverter,
            videoToolConverter,
            audioToolConverter,
            new ObjectMapper(),
            directExecutor
        );
        JobMeta queued = meta(TaskType.IMAGE_RESIZE, Map.of("width", 32, "outputFormat", "png"));
        JobMeta processing = meta(TaskType.IMAGE_RESIZE, Map.of("width", 32, "outputFormat", "png"));
        when(jobService.readMeta(queued.getJobId())).thenReturn(queued, processing);

        service.submit(queued);

        ArgumentCaptor<ToolParams> paramsCaptor = ArgumentCaptor.forClass(ToolParams.class);
        verify(imageConverter).resize(eq(processing), paramsCaptor.capture());
        assertThat(paramsCaptor.getValue().getWidth()).isEqualTo(32);
        assertThat(paramsCaptor.getValue().getOutputFormat()).isEqualTo("png");
        var inOrder = inOrder(jobService);
        inOrder.verify(jobService).updateStatus(queued.getJobId(), JobStatus.PROCESSING, "Conversion in progress");
        inOrder.verify(jobService).updateStatus(queued.getJobId(), JobStatus.DONE, "Conversion completed");
    }

    @Test
    void dispatchesImagesToPdfAndPdfToImagesToNewConverters() throws Exception {
        assertDispatch(TaskType.IMAGES_TO_PDF);
        assertDispatch(TaskType.PDF_TO_IMAGES);
    }

    private void assertDispatch(TaskType taskType) throws Exception {
        JobService jobService = mock(JobService.class);
        OfficeConverter officeConverter = mock(OfficeConverter.class);
        FfmpegConverter ffmpegConverter = mock(FfmpegConverter.class);
        ImageConverter imageConverter = mock(ImageConverter.class);
        PdfConverter pdfConverter = mock(PdfConverter.class);
        VideoToolConverter videoToolConverter = mock(VideoToolConverter.class);
        AudioToolConverter audioToolConverter = mock(AudioToolConverter.class);
        ConvertService service = new ConvertService(
            jobService,
            officeConverter,
            ffmpegConverter,
            imageConverter,
            pdfConverter,
            videoToolConverter,
            audioToolConverter,
            new ObjectMapper(),
            Runnable::run
        );
        JobMeta queued = meta(taskType, Map.of());
        JobMeta processing = meta(taskType, Map.of());
        when(jobService.readMeta(queued.getJobId())).thenReturn(queued, processing);

        service.submit(queued);

        if (taskType == TaskType.IMAGES_TO_PDF) {
            verify(imageConverter).imagesToPdf(eq(processing), any(ToolParams.class));
        } else {
            verify(pdfConverter).pdfToImages(eq(processing), any(ToolParams.class));
        }
        verify(jobService).updateStatus(queued.getJobId(), JobStatus.DONE, "Conversion completed");
    }

    @Test
    void dispatchesAudioAndVideoToolTasks() throws Exception {
        assertToolDispatch(TaskType.VIDEO_REVERSE);
        assertToolDispatch(TaskType.AUDIO_SPEED);
        assertToolDispatch(TaskType.AUDIO_MERGE);
        assertToolDispatch(TaskType.AUDIO_CUT);
    }

    private void assertToolDispatch(TaskType taskType) throws Exception {
        JobService jobService = mock(JobService.class);
        OfficeConverter officeConverter = mock(OfficeConverter.class);
        FfmpegConverter ffmpegConverter = mock(FfmpegConverter.class);
        ImageConverter imageConverter = mock(ImageConverter.class);
        PdfConverter pdfConverter = mock(PdfConverter.class);
        VideoToolConverter videoToolConverter = mock(VideoToolConverter.class);
        AudioToolConverter audioToolConverter = mock(AudioToolConverter.class);
        ConvertService service = new ConvertService(
            jobService,
            officeConverter,
            ffmpegConverter,
            imageConverter,
            pdfConverter,
            videoToolConverter,
            audioToolConverter,
            new ObjectMapper(),
            Runnable::run
        );
        Map<String, Object> params = paramsFor(taskType);
        JobMeta queued = meta(taskType, params);
        JobMeta processing = meta(taskType, params);
        when(jobService.readMeta(queued.getJobId())).thenReturn(queued, processing);

        service.submit(queued);

        if (taskType == TaskType.VIDEO_REVERSE) {
            verify(videoToolConverter).reverse(eq(processing), any(ToolParams.class));
        } else if (taskType == TaskType.AUDIO_SPEED) {
            verify(audioToolConverter).speed(eq(processing), any(ToolParams.class));
        } else if (taskType == TaskType.AUDIO_MERGE) {
            verify(audioToolConverter).merge(eq(processing), any(ToolParams.class));
        } else {
            verify(audioToolConverter).cut(eq(processing), any(ToolParams.class));
        }
        verify(jobService).updateStatus(queued.getJobId(), JobStatus.DONE, "Conversion completed");
    }

    @Test
    void converterExceptionSetsErrorAfterProcessing() throws Exception {
        JobService jobService = mock(JobService.class);
        OfficeConverter officeConverter = mock(OfficeConverter.class);
        FfmpegConverter ffmpegConverter = mock(FfmpegConverter.class);
        ImageConverter imageConverter = mock(ImageConverter.class);
        PdfConverter pdfConverter = mock(PdfConverter.class);
        VideoToolConverter videoToolConverter = mock(VideoToolConverter.class);
        AudioToolConverter audioToolConverter = mock(AudioToolConverter.class);
        ConvertService service = new ConvertService(
            jobService,
            officeConverter,
            ffmpegConverter,
            imageConverter,
            pdfConverter,
            videoToolConverter,
            audioToolConverter,
            new ObjectMapper(),
            Runnable::run
        );
        JobMeta queued = meta(TaskType.IMAGE_RESIZE, Map.of("width", 32, "outputFormat", "png"));
        JobMeta processing = meta(TaskType.IMAGE_RESIZE, Map.of("width", 32, "outputFormat", "png"));
        when(jobService.readMeta(queued.getJobId())).thenReturn(queued, processing);
        doThrow(new RuntimeException("resize failed")).when(imageConverter).resize(eq(processing), any(ToolParams.class));

        service.submit(queued);

        var inOrder = inOrder(jobService);
        inOrder.verify(jobService).updateStatus(queued.getJobId(), JobStatus.PROCESSING, "Conversion in progress");
        inOrder.verify(jobService).updateStatus(queued.getJobId(), JobStatus.ERROR, "resize failed");
    }

    private JobMeta meta(TaskType taskType, Map<String, Object> params) {
        JobMeta meta = new JobMeta();
        meta.setJobId(UUID.randomUUID().toString());
        meta.setTaskType(taskType);
        meta.setParams(params);
        meta.setOutputPath("output");
        meta.setInputPath("input");
        return meta;
    }

    private Map<String, Object> paramsFor(TaskType taskType) {
        return switch (taskType) {
            case VIDEO_REVERSE -> Map.of("outputFormat", "mp4", "keepAudio", true);
            case AUDIO_SPEED -> Map.of("outputFormat", "mp3", "speed", 1.5);
            case AUDIO_MERGE -> Map.of("outputFormat", "mp3");
            case AUDIO_CUT -> Map.of("outputFormat", "mp3", "startSeconds", 1.0, "endSeconds", 4.0);
            default -> Map.of();
        };
    }
}
