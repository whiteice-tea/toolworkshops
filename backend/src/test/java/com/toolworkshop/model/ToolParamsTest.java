package com.toolworkshop.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolParamsTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void parsesImageResizeParams() throws Exception {
        ToolParams params = ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":1280,\"height\":720,\"keepRatio\":true,\"outputFormat\":\"jpg\",\"quality\":82}"
        );

        assertThat(params.getWidth()).isEqualTo(1280);
        assertThat(params.getHeight()).isEqualTo(720);
        assertThat(params.isKeepRatio()).isTrue();
        assertThat(params.getOutputFormat()).isEqualTo("jpg");
        assertThat(params.getQuality()).isEqualTo(82);
    }

    @Test
    void parsesOrderingForImagesToPdf() throws Exception {
        ToolParams params = ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"pageSize\":\"A4\",\"orientation\":\"portrait\",\"marginMm\":10,\"order\":[2,0,1]}"
        );

        assertThat(params.getPageSize()).isEqualTo("A4");
        assertThat(params.getOrientation()).isEqualTo("portrait");
        assertThat(params.getMarginMm()).isEqualTo(10);
        assertThat(params.getOrder()).containsExactly(2, 0, 1);
    }

    @Test
    void validatesAudioCutTimeRange() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_CUT,
            "{\"startSeconds\":30,\"endSeconds\":10,\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("startSeconds must be less than endSeconds");
    }

    @Test
    void providesDefaultsForMissingJson() throws Exception {
        ToolParams params = ToolParams.fromJson(objectMapper, TaskType.PDF_TO_IMAGES, null);

        assertThat(params.getDpi()).isEqualTo(144);
        assertThat(params.getOutputFormat()).isEqualTo("png");
        assertThat(params.getQuality()).isEqualTo(82);
        assertThat(params.getMarginMm()).isEqualTo(10);
        assertThat(params.isKeepAudio()).isFalse();
        assertThat(params.asMap()).containsEntry("outputFormat", "png");
        assertThat(params.asMap()).containsEntry("keepAudio", false);
    }

    @Test
    void pdfToImagesOnlyAllowsPngOutput() throws Exception {
        ToolParams params = ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"outputFormat\":\"png\"}"
        );

        assertThat(params.getOutputFormat()).isEqualTo("png");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"outputFormat\":\"jpeg\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"outputFormat\":\"webp\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");
    }

    @Test
    void rejectsUnsupportedOutputFormatForAudioSpeed() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_SPEED,
            "{\"speed\":1.25,\"outputFormat\":\"flac\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");
    }

    @Test
    void rejectsJpegOutputForImageResize() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":100,\"outputFormat\":\"jpeg\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");
    }

    @Test
    void rejectsWebpOutputForImageResize() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":100,\"outputFormat\":\"webp\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");
    }

    @Test
    void rejectsImageResizeWithoutDimensions() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"outputFormat\":\"png\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("width or height is required");
    }

    @Test
    void rejectsNonPositiveImageResizeDimensions() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":0,\"outputFormat\":\"png\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("width must be greater than 0");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"height\":-10,\"outputFormat\":\"png\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("height must be greater than 0");
    }

    @Test
    void rejectsDecimalValuesForIntegerParams() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":100,\"quality\":82.9}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("quality must be an integer");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"dpi\":72.5}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dpi must be an integer");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"order\":[1.9]}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("order entries must be integers");
    }

    @Test
    void rejectsOverflowingIntegerParams() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":999999999999999999999999,\"outputFormat\":\"png\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("width must be an integer within 32-bit range");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"order\":[999999999999999999999999]}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("order entries must be an integer within 32-bit range");
    }

    @Test
    void rejectsNonFiniteDoubleParams() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_SPEED,
            "{\"speed\":\"NaN\",\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("speed must be finite");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_CUT,
            "{\"startSeconds\":\"Infinity\",\"endSeconds\":10,\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("startSeconds must be finite");
    }

    @Test
    void validationOnlyAppliesParamsUsedByTask() throws Exception {
        ToolParams imagesToPdf = ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"dpi\":999}"
        );
        ToolParams pdfToImages = ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"marginMm\":51}"
        );

        assertThat(imagesToPdf.getDpi()).isEqualTo(144);
        assertThat(pdfToImages.getMarginMm()).isEqualTo(10);
    }

    @Test
    void parsingOnlyAppliesParamsUsedByTask() throws Exception {
        ToolParams imagesToPdf = ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"dpi\":72.5}"
        );
        ToolParams pdfToImages = ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"keepAudio\":\"yes\"}"
        );

        assertThat(imagesToPdf.getDpi()).isEqualTo(144);
        assertThat(pdfToImages.isKeepAudio()).isFalse();
    }

    @Test
    void rejectsInvalidBooleanStrings() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.VIDEO_REVERSE,
            "{\"keepAudio\":\"yes\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("keepAudio must be true or false");
    }

    @Test
    void rejectsInvalidJsonWithClearMessage() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":100"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("params must be valid JSON");
    }

    @Test
    void validatesCommonNumericAndEnumBounds() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGE_RESIZE,
            "{\"width\":100,\"quality\":101}"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("quality must be between 1 and 100");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"pageSize\":\"LEGAL\"}"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("pageSize must be A4 or LETTER");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"orientation\":\"sideways\"}"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("orientation must be portrait or landscape");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.IMAGES_TO_PDF,
            "{\"marginMm\":51}"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("marginMm must be between 0 and 50");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.PDF_TO_IMAGES,
            "{\"dpi\":301}"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dpi must be between 72 and 300");
    }

    @Test
    void parsesVideoReverseParamsAndValidatesVideoFormat() throws Exception {
        ToolParams params = ToolParams.fromJson(
            objectMapper,
            TaskType.VIDEO_REVERSE,
            "{\"outputFormat\":\"webm\",\"quality\":73,\"keepAudio\":true}"
        );

        assertThat(params.getOutputFormat()).isEqualTo("webm");
        assertThat(params.getQuality()).isEqualTo(73);
        assertThat(params.isKeepAudio()).isTrue();

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.VIDEO_REVERSE,
            "{\"outputFormat\":\"flv\"}"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unsupported outputFormat");
    }

    @Test
    void validatesAudioSpeedBounds() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_SPEED,
            "{\"speed\":4.01,\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("speed must be between 0.25 and 4.0");
    }

    @Test
    void validatesAudioCutPositiveTimeRange() {
        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_CUT,
            "{\"startSeconds\":-1,\"endSeconds\":10,\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("startSeconds must be greater than or equal to 0");

        assertThatThrownBy(() -> ToolParams.fromJson(
            objectMapper,
            TaskType.AUDIO_CUT,
            "{\"startSeconds\":0,\"endSeconds\":0,\"outputFormat\":\"mp3\"}"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("endSeconds must be greater than 0");
    }
}
