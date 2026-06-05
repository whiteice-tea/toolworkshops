package com.toolworkshop.convert;

import com.toolworkshop.model.QualityPreset;
import com.toolworkshop.model.VideoTargetFormat;
import com.toolworkshop.util.ProcessUtil;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class FfmpegConverter {

    private static final int TAIL_LINES = 80;

    public void convert(Path inputPath, Path outputPath, VideoTargetFormat targetFormat, QualityPreset qualityPreset)
        throws Exception {

        QualityPreset quality = qualityPreset == null ? QualityPreset.MEDIUM : qualityPreset;
        List<String> command = buildCommand(inputPath, outputPath, targetFormat, quality);
        ProcessUtil.CommandResult result = ProcessUtil.run(command, outputPath.getParent(), Duration.ofHours(2), TAIL_LINES);

        if (result.exitCode() != 0) {
            String message = "Video conversion failed: " + result.summary();
            if (targetFormat == VideoTargetFormat.WEBM) {
                message += " | WEBM requires libvpx-vp9 + libopus support";
            }
            throw new RuntimeException(message);
        }

        if (!Files.exists(outputPath)) {
            throw new RuntimeException("Video conversion failed: output file not found");
        }
    }

    private List<String> buildCommand(Path inputPath, Path outputPath, VideoTargetFormat targetFormat, QualityPreset quality) {
        if (targetFormat == null) {
            throw new IllegalArgumentException("targetFormat is required for VIDEO_CONVERT");
        }

        List<String> command = new ArrayList<>();
        command.add("ffmpeg");
        command.add("-y");
        command.add("-i");
        command.add(inputPath.toString());

        switch (targetFormat) {
            case MP4, M4V, MKV, MOV, AVI -> {
                command.add("-c:v");
                command.add("libx264");
                command.add("-preset");
                command.add(quality.ffmpegPreset());
                command.add("-crf");
                command.add(String.valueOf(quality.crf()));
                command.add("-c:a");
                command.add("aac");
                command.add("-b:a");
                command.add("128k");
                if (targetFormat == VideoTargetFormat.MP4 || targetFormat == VideoTargetFormat.M4V) {
                    command.add("-movflags");
                    command.add("+faststart");
                }
            }
            case WEBM -> {
                command.add("-c:v");
                command.add("libvpx-vp9");
                command.add("-b:v");
                command.add("0");
                command.add("-crf");
                command.add(String.valueOf(quality.crfWebm()));
                command.add("-c:a");
                command.add("libopus");
            }
            case MP3 -> {
                command.add("-vn");
                command.add("-c:a");
                command.add("libmp3lame");
                command.add("-q:a");
                command.add("4");
            }
            case WAV -> {
                command.add("-vn");
                command.add("-acodec");
                command.add("pcm_s16le");
            }
        }

        command.add(outputPath.toString());
        return command;
    }

    public static List<String> videoReverseCommand(Path inputPath, Path outputPath, boolean keepAudio, String preset) {
        List<String> command = new ArrayList<>();
        command.add("ffmpeg");
        command.add("-y");
        command.add("-i");
        command.add(inputPath.toString());
        command.add("-vf");
        command.add("reverse");
        if (keepAudio) {
            command.add("-af");
            command.add("areverse");
        } else {
            command.add("-an");
        }
        command.add("-preset");
        command.add(preset);
        command.add(outputPath.toString());
        return command;
    }

    public static List<String> audioCutCommand(Path inputPath, Path outputPath, double startSeconds, double endSeconds) {
        return List.of(
            "ffmpeg",
            "-y",
            "-ss",
            String.valueOf(startSeconds),
            "-to",
            String.valueOf(endSeconds),
            "-i",
            inputPath.toString(),
            outputPath.toString()
        );
    }

    public static String audioSpeedFilter(double speed) {
        List<String> filters = new ArrayList<>();
        double remaining = speed;
        while (remaining > 2.0) {
            filters.add("atempo=2.0");
            remaining = remaining / 2.0;
        }
        while (remaining < 0.5) {
            filters.add("atempo=0.5");
            remaining = remaining / 0.5;
        }
        filters.add("atempo=" + trimDouble(remaining));
        return String.join(",", filters);
    }

    private static String trimDouble(double value) {
        String text = String.format(Locale.ROOT, "%.6f", value);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
