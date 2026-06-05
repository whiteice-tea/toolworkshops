package com.toolworkshop.model;

import org.junit.jupiter.api.Test;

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
        assertThat(TaskType.IMAGE_RESIZE.allowedInputExtensions()).containsExactlyInAnyOrder(".jpg", ".jpeg", ".png");
        assertThat(TaskType.IMAGES_TO_PDF.allowedInputExtensions()).containsExactlyInAnyOrder(".jpg", ".jpeg", ".png");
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
        assertThat(TaskType.IMAGE_RESIZE.minFiles()).isEqualTo(1);
        assertThat(TaskType.IMAGE_RESIZE.maxFiles()).isEqualTo(100);
        assertThat(TaskType.IMAGE_RESIZE.defaultResultMode()).isEqualTo(JobResultMode.ZIP);
        assertThat(TaskType.VIDEO_REVERSE.maxFiles()).isEqualTo(20);
        assertThat(TaskType.VIDEO_REVERSE.defaultResultMode()).isEqualTo(JobResultMode.ZIP);
        assertThat(TaskType.AUDIO_SPEED.maxFiles()).isEqualTo(100);
        assertThat(TaskType.AUDIO_SPEED.defaultResultMode()).isEqualTo(JobResultMode.ZIP);
        assertThat(TaskType.AUDIO_CUT.maxFiles()).isEqualTo(100);
        assertThat(TaskType.AUDIO_CUT.defaultResultMode()).isEqualTo(JobResultMode.ZIP);
        assertThat(TaskType.AUDIO_MERGE.minFiles()).isEqualTo(2);
        assertThat(TaskType.AUDIO_MERGE.maxFiles()).isEqualTo(100);
        assertThat(TaskType.AUDIO_MERGE.defaultResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(TaskType.IMAGES_TO_PDF.minFiles()).isEqualTo(1);
        assertThat(TaskType.IMAGES_TO_PDF.maxFiles()).isEqualTo(100);
        assertThat(TaskType.IMAGES_TO_PDF.defaultResultMode()).isEqualTo(JobResultMode.SINGLE_FILE);
        assertThat(TaskType.PDF_TO_IMAGES.maxFiles()).isEqualTo(20);
        assertThat(TaskType.PDF_TO_IMAGES.defaultResultMode()).isEqualTo(JobResultMode.ZIP);
    }

    @Test
    void inputFileMetaExposesRequiredPlanFields() {
        InputFileMeta meta = new InputFileMeta();

        meta.setOriginalFilename("source.png");
        meta.setExtension(".png");
        meta.setPath("/tmp/input-0.png");
        meta.setSizeBytes(1234);
        meta.setOrderIndex(2);

        assertThat(meta.getOriginalFilename()).isEqualTo("source.png");
        assertThat(meta.getExtension()).isEqualTo(".png");
        assertThat(meta.getPath()).isEqualTo("/tmp/input-0.png");
        assertThat(meta.getSizeBytes()).isEqualTo(1234);
        assertThat(meta.getOrderIndex()).isEqualTo(2);
    }
}
