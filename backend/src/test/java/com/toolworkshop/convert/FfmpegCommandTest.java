package com.toolworkshop.convert;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FfmpegCommandTest {

    @Test
    void buildsVideoReverseCommandWithoutAudio() {
        assertThat(FfmpegConverter.videoReverseCommand(Path.of("input.mp4"), Path.of("output.mp4"), false, "medium"))
            .containsExactly("ffmpeg", "-y", "-i", "input.mp4", "-vf", "reverse", "-an", "-preset", "medium", "output.mp4");
    }

    @Test
    void buildsVideoReverseCommandWithAudio() {
        assertThat(FfmpegConverter.videoReverseCommand(Path.of("input.mp4"), Path.of("output.mp4"), true, "slow"))
            .containsExactly("ffmpeg", "-y", "-i", "input.mp4", "-vf", "reverse", "-af", "areverse", "-preset", "slow", "output.mp4");
    }

    @Test
    void buildsAudioCutCommand() {
        assertThat(FfmpegConverter.audioCutCommand(Path.of("input.mp3"), Path.of("output.mp3"), 5.0, 12.5))
            .containsExactly("ffmpeg", "-y", "-ss", "5.0", "-to", "12.5", "-i", "input.mp3", "output.mp3");
    }

    @Test
    void buildsAudioSpeedFilterChain() {
        assertThat(FfmpegConverter.audioSpeedFilter(3.0)).isEqualTo("atempo=2.0,atempo=1.5");
        assertThat(FfmpegConverter.audioSpeedFilter(0.25)).isEqualTo("atempo=0.5,atempo=0.5");
        assertThat(FfmpegConverter.audioSpeedFilter(1.25)).isEqualTo("atempo=1.25");
    }
}
