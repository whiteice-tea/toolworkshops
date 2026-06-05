package com.toolworkshop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobServiceTest {
    @TempDir
    Path jobsRoot;

    private JobService service() {
        return new JobService(new ObjectMapper().registerModule(new JavaTimeModule()), jobsRoot.toString(), 600);
    }

    @Test
    void createsMultiFileJobAndPersistsUploadedFiles() throws Exception {
        JobMeta created = service().createJob(
            List.of("First Image.JPG", "second.png"),
            TaskType.IMAGES_TO_PDF,
            null,
            QualityPreset.MEDIUM,
            Map.of("pageSize", "A4")
        );

        JobMeta saved = service().saveUploadedFiles(created, List.of(
            new MockMultipartFile("files", "First Image.JPG", "image/jpeg", "first".getBytes()),
            new MockMultipartFile("files", "second.png", "image/png", "second".getBytes())
        ));

        assertThat(saved.getResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(saved.getParams()).containsEntry("pageSize", "A4");
        assertThat(saved.getOutputFilename()).endsWith(".pdf");
        assertThat(saved.getInputFiles()).hasSize(2);

        InputFileMeta first = saved.getInputFiles().get(0);
        InputFileMeta second = saved.getInputFiles().get(1);

        assertThat(first.getOriginalFilename()).isEqualTo("First Image.JPG");
        assertThat(first.getSanitizedFilename()).isEqualTo("First_Image.JPG");
        assertThat(first.getExtension()).isEqualTo(".jpg");
        assertThat(first.getStoredFilename()).isEqualTo("input-001.jpg");
        assertThat(first.getRelativePath()).isEqualTo("input-001.jpg");
        assertThat(first.getContentType()).isEqualTo("image/jpeg");
        assertThat(first.getOrderIndex()).isZero();
        assertThat(first.getSizeBytes()).isEqualTo(5);
        assertThat(Path.of(first.getPath()).getFileName().toString()).isEqualTo("input-001.jpg");
        assertThat(Files.readString(Path.of(first.getPath()))).isEqualTo("first");

        assertThat(second.getOriginalFilename()).isEqualTo("second.png");
        assertThat(second.getSanitizedFilename()).isEqualTo("second.png");
        assertThat(second.getExtension()).isEqualTo(".png");
        assertThat(second.getStoredFilename()).isEqualTo("input-002.png");
        assertThat(second.getRelativePath()).isEqualTo("input-002.png");
        assertThat(second.getContentType()).isEqualTo("image/png");
        assertThat(second.getOrderIndex()).isEqualTo(1);
        assertThat(second.getSizeBytes()).isEqualTo(6);
        assertThat(Path.of(second.getPath()).getFileName().toString()).isEqualTo("input-002.png");
        assertThat(Files.readString(Path.of(second.getPath()))).isEqualTo("second");
    }

    @Test
    void usesZipOutputForPdfToImages() {
        JobMeta meta = service().createJob(
            List.of("source.pdf"),
            TaskType.PDF_TO_IMAGES,
            null,
            QualityPreset.MEDIUM,
            Map.of()
        );

        assertThat(meta.getResultMode()).isEqualTo(JobResultMode.ZIP);
        assertThat(meta.getOutputFilename()).endsWith(".zip");
        assertThat(meta.getOutputPath()).endsWith("output.zip");
    }

    @Test
    void usesSingleOutputForSingleImageResize() {
        JobMeta meta = service().createJob(
            List.of("photo.jpg"),
            TaskType.IMAGE_RESIZE,
            null,
            QualityPreset.MEDIUM,
            Map.of("outputFormat", "jpg")
        );

        assertThat(meta.getResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(meta.getOutputFilename()).endsWith(".jpg");
        assertThat(meta.getOutputPath()).endsWith("output.jpg");
    }

    @Test
    void legacySingleFileCreateAndSaveStillWorks() throws Exception {
        JobService jobService = service();
        JobMeta created = jobService.createJob(
            "report.docx",
            ".docx",
            TaskType.DOC_TO_PDF,
            null,
            QualityPreset.MEDIUM
        );

        jobService.saveUploadedFile(created, new MockMultipartFile(
            "file",
            "report.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "legacy".getBytes()
        ));
        JobMeta saved = jobService.getJobOrThrow(created.getJobId());

        assertThat(saved.getResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(saved.getInputFilename()).isEqualTo("report.docx");
        assertThat(saved.getInputPath()).isNotBlank();
        assertThat(Files.readString(Path.of(saved.getInputPath()))).isEqualTo("legacy");
    }

    @Test
    void rejectsTooFewFilesBeforeWritingMetadata() {
        assertThatThrownBy(() -> service().createJob(
            List.of("audio.mp3"),
            TaskType.AUDIO_MERGE,
            null,
            QualityPreset.MEDIUM,
            Map.of()
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(error -> ((ResponseStatusException) error).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(service().listMetaFiles()).isEmpty();
    }

    @Test
    void rejectsUnsupportedExtensionBeforeWritingMetadata() {
        assertThatThrownBy(() -> service().createJob(
            List.of("notes.txt"),
            TaskType.IMAGE_RESIZE,
            null,
            QualityPreset.MEDIUM,
            Map.of()
        ))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Unsupported input extension");

        assertThat(service().listMetaFiles()).isEmpty();
    }

    @Test
    void legacyJobFirstInputMetadataUsesConsistentStoredFilename() {
        JobMeta meta = service().createJob(
            "report.docx",
            ".docx",
            TaskType.DOC_TO_PDF,
            null,
            QualityPreset.MEDIUM
        );

        InputFileMeta inputFile = meta.getInputFiles().get(0);

        assertThat(Path.of(inputFile.getPath()).getFileName().toString())
            .isEqualTo(inputFile.getStoredFilename());
    }

    @Test
    void sanitizesMultiFileOriginalFilenamesInMetadata() {
        JobMeta meta = service().createJob(
            List.of("folder/Bad Name.JPG"),
            TaskType.IMAGE_RESIZE,
            null,
            QualityPreset.MEDIUM,
            Map.of()
        );

        InputFileMeta inputFile = meta.getInputFiles().get(0);

        assertThat(inputFile.getOriginalFilename()).isEqualTo("folder/Bad Name.JPG");
        assertThat(inputFile.getSanitizedFilename()).isEqualTo("Bad_Name.JPG");
        assertThat(inputFile.getExtension()).isEqualTo(".jpg");
        assertThat(Path.of(inputFile.getPath()).getFileName().toString()).isEqualTo("input-001.jpg");
    }

    @Test
    void createsJobFromMultipartFilesWithToolParamsAndRequestedResultMode() throws Exception {
        ToolParams params = ToolParams.fromJson(
            new ObjectMapper(),
            TaskType.IMAGES_TO_PDF,
            "{\"pageSize\":\"LETTER\",\"orientation\":\"landscape\",\"marginMm\":12}"
        );
        JobMeta meta = service().createJob(
            TaskType.IMAGES_TO_PDF,
            List.of(
                new MockMultipartFile("files", "cover page.JPG", "image/jpeg", "cover".getBytes()),
                new MockMultipartFile("files", "inside.png", "image/png", "inside".getBytes())
            ),
            params,
            JobResultMode.SINGLE_FILE
        );

        assertThat(meta.getResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(meta.getParams())
            .containsEntry("pageSize", "LETTER")
            .containsEntry("orientation", "landscape")
            .containsEntry("marginMm", 12);
        assertThat(meta.getInputFiles()).hasSize(2);
        assertThat(Files.readString(Path.of(meta.getInputFiles().get(0).getPath()))).isEqualTo("cover");
        assertThat(Files.readString(Path.of(meta.getInputFiles().get(1).getPath()))).isEqualTo("inside");
    }

    @Test
    void multipartCreatePersistsCompleteInputMetadata() throws Exception {
        ToolParams params = ToolParams.fromJson(
            new ObjectMapper(),
            TaskType.IMAGE_RESIZE,
            "{\"width\":120,\"outputFormat\":\"png\"}"
        );
        JobMeta meta = service().createJob(
            TaskType.IMAGE_RESIZE,
            List.of(new MockMultipartFile("files", "folder/Bad Name.JPG", "image/jpeg", "image".getBytes())),
            params,
            JobResultMode.SINGLE_FILE
        );

        InputFileMeta inputFile = meta.getInputFiles().get(0);

        assertThat(inputFile.getOriginalFilename()).isEqualTo("folder/Bad Name.JPG");
        assertThat(inputFile.getSanitizedFilename()).isEqualTo("Bad_Name.JPG");
        assertThat(inputFile.getStoredFilename()).isEqualTo("input-001.jpg");
        assertThat(inputFile.getExtension()).isEqualTo(".jpg");
        assertThat(inputFile.getContentType()).isEqualTo("image/jpeg");
        assertThat(inputFile.getSizeBytes()).isEqualTo(5);
        assertThat(inputFile.getRelativePath()).isEqualTo("input-001.jpg");
        assertThat(inputFile.getPath()).endsWith("input-001.jpg");
    }

    @Test
    void jobMetaGettersDoNotExposeMutableCollections() {
        JobMeta meta = new JobMeta();
        InputFileMeta inputFile = new InputFileMeta();
        inputFile.setOriginalFilename("source.png");
        meta.setInputFiles(List.of(inputFile));
        meta.setParams(Map.of("outputFormat", "png"));

        assertThatThrownBy(() -> meta.getInputFiles().clear())
            .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> meta.getParams().put("outputFormat", "jpg"))
            .isInstanceOf(UnsupportedOperationException.class);

        assertThat(meta.getInputFiles()).hasSize(1);
        assertThat(meta.getParams()).containsEntry("outputFormat", "png");
    }
}
