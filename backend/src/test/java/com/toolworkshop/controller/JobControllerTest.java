package com.toolworkshop.controller;

import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.JobStatus;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.model.VideoTargetFormat;
import com.toolworkshop.service.ConvertService;
import com.toolworkshop.service.JobService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobController.class)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobService jobService;

    @MockBean
    private ConvertService convertService;

    @Test
    void acceptsFilesArrayAndJsonParamsForImagesToPdfAndSubmitsJob() throws Exception {
        JobMeta meta = meta();
        when(jobService.createJob(eq(TaskType.IMAGES_TO_PDF), anyList(), any(ToolParams.class), eq(JobResultMode.SINGLE_FILE)))
            .thenReturn(meta);
        when(jobService.getTtlSeconds()).thenReturn(600L);

        mockMvc.perform(multipart("/api/jobs")
                .file(image("files", "cover.jpg"))
                .file(image("files", "page.png"))
                .param("task", "IMAGES_TO_PDF")
                .param("params", "{\"pageSize\":\"LETTER\",\"orientation\":\"landscape\",\"marginMm\":12,\"order\":[1,0]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value(meta.getJobId()))
            .andExpect(jsonPath("$.status").value(JobStatus.QUEUED.name()))
            .andExpect(jsonPath("$.expiresInSeconds").value(600));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MultipartFile>> filesCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<ToolParams> paramsCaptor = ArgumentCaptor.forClass(ToolParams.class);

        verify(jobService).createJob(
            eq(TaskType.IMAGES_TO_PDF),
            filesCaptor.capture(),
            paramsCaptor.capture(),
            eq(JobResultMode.SINGLE_FILE)
        );
        assertThat(filesCaptor.getValue()).extracting(MultipartFile::getOriginalFilename)
            .containsExactly("cover.jpg", "page.png");
        assertThat(paramsCaptor.getValue().asMap())
            .containsEntry("pageSize", "LETTER")
            .containsEntry("orientation", "landscape")
            .containsEntry("marginMm", 12)
            .containsEntry("order", List.of(1, 0));
        verify(convertService).submit(meta);
    }

    @Test
    void acceptsLegacyFileForDocToPdf() throws Exception {
        JobMeta meta = meta();
        when(jobService.createJob(eq(TaskType.DOC_TO_PDF), anyList(), any(ToolParams.class), eq(JobResultMode.SINGLE_FILE)))
            .thenReturn(meta);
        when(jobService.getTtlSeconds()).thenReturn(600L);

        MockMultipartFile file = new MockMultipartFile(
            "file",
            "report.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "doc".getBytes()
        );

        mockMvc.perform(multipart("/jobs")
                .file(file)
                .param("task", "DOC_TO_PDF"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value(meta.getJobId()));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MultipartFile>> filesCaptor = ArgumentCaptor.forClass(List.class);
        verify(jobService).createJob(
            eq(TaskType.DOC_TO_PDF),
            filesCaptor.capture(),
            any(ToolParams.class),
            eq(JobResultMode.SINGLE_FILE)
        );
        assertThat(filesCaptor.getValue()).extracting(MultipartFile::getOriginalFilename)
            .containsExactly("report.docx");
        verify(jobService, never()).saveUploadedFile(eq(meta), any(MultipartFile.class));
        verify(convertService).submit(meta);
    }

    @Test
    void filesArrayWinsWhenMixedWithLegacyFile() throws Exception {
        JobMeta meta = meta();
        when(jobService.createJob(eq(TaskType.DOC_TO_PDF), anyList(), any(ToolParams.class), eq(JobResultMode.SINGLE_FILE)))
            .thenReturn(meta);
        when(jobService.getTtlSeconds()).thenReturn(600L);

        mockMvc.perform(multipart("/api/jobs")
                .file(new MockMultipartFile("files", "canonical.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "doc".getBytes()))
                .file(new MockMultipartFile("file", "ignored.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "ignored".getBytes()))
                .param("task", "DOC_TO_PDF"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value(meta.getJobId()));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MultipartFile>> filesCaptor = ArgumentCaptor.forClass(List.class);
        verify(jobService).createJob(
            eq(TaskType.DOC_TO_PDF),
            filesCaptor.capture(),
            any(ToolParams.class),
            eq(JobResultMode.SINGLE_FILE)
        );
        assertThat(filesCaptor.getValue()).extracting(MultipartFile::getOriginalFilename)
            .containsExactly("canonical.docx");
        verify(convertService).submit(meta);
    }

    @Test
    void rejectsUnsupportedExtensionForImageResize() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(new MockMultipartFile("files", "notes.txt", "text/plain", "text".getBytes()))
                .param("task", "IMAGE_RESIZE")
                .param("params", "{\"width\":100,\"outputFormat\":\"png\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void rejectsTooFewFilesForAudioMerge() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(new MockMultipartFile("files", "song.mp3", "audio/mpeg", "audio".getBytes()))
                .param("task", "AUDIO_MERGE"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void rejectsInvalidParamsJson() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(image("files", "photo.png"))
                .param("task", "IMAGE_RESIZE")
                .param("params", "{\"width\":100"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void rejectsWebpOutputFormatForImageResize() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(image("files", "photo.png"))
                .param("task", "IMAGE_RESIZE")
                .param("params", "{\"width\":100,\"outputFormat\":\"webp\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void rejectsWebpInputForImageResize() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(image("files", "photo.webp"))
                .param("task", "IMAGE_RESIZE")
                .param("params", "{\"width\":100,\"outputFormat\":\"png\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void rejectsOverflowingIntegerParamsAsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(image("files", "photo.png"))
                .param("task", "IMAGE_RESIZE")
                .param("params", "{\"width\":999999999999999999999999,\"outputFormat\":\"png\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void rejectsNonFiniteDoubleParamsAsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/jobs")
                .file(new MockMultipartFile("files", "song.mp3", "audio/mpeg", "audio".getBytes()))
                .param("task", "AUDIO_SPEED")
                .param("params", "{\"speed\":\"NaN\",\"outputFormat\":\"mp3\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService, convertService);
    }

    @Test
    void videoConvertStillAcceptsLegacyTargetFormatAndQualityParams() throws Exception {
        JobMeta meta = meta();
        when(jobService.createJob("clip.mp4", ".mp4", TaskType.VIDEO_CONVERT, VideoTargetFormat.WEBM, QualityPreset.HIGH))
            .thenReturn(meta);
        when(jobService.getTtlSeconds()).thenReturn(600L);

        MockMultipartFile file = new MockMultipartFile("file", "clip.mp4", "video/mp4", "video".getBytes());

        mockMvc.perform(multipart("/api/jobs")
                .file(file)
                .param("task", "VIDEO_CONVERT")
                .param("targetFormat", "webm")
                .param("quality", "HIGH"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jobId").value(meta.getJobId()));

        verify(jobService).createJob("clip.mp4", ".mp4", TaskType.VIDEO_CONVERT, VideoTargetFormat.WEBM, QualityPreset.HIGH);
        verify(jobService).saveUploadedFile(meta, file);
        verify(jobService, never()).createJob(eq(TaskType.VIDEO_CONVERT), anyList(), any(ToolParams.class), eq(JobResultMode.SINGLE_FILE));
        verify(convertService).submit(meta);
    }

    private MockMultipartFile image(String fieldName, String filename) {
        return new MockMultipartFile(fieldName, filename, "image/png", "image".getBytes());
    }

    private JobMeta meta() {
        JobMeta meta = new JobMeta();
        meta.setJobId(UUID.randomUUID().toString());
        meta.setStatus(JobStatus.QUEUED);
        return meta;
    }
}
