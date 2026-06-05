package com.toolworkshop.convert;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.ProcessUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AudioToolConverterTest {

    @TempDir
    Path dir;

    @Test
    void speedFailsWhenFfmpegReportsSuccessButOutputIsMissing() throws Exception {
        Path input = dir.resolve("input.mp3");
        Files.writeString(input, "not real audio");
        JobMeta meta = meta(TaskType.AUDIO_SPEED, List.of(input), dir.resolve("speed.mp3"));
        ToolParams params = ToolParams.fromJson(
            new ObjectMapper(),
            TaskType.AUDIO_SPEED,
            "{\"outputFormat\":\"mp3\",\"speed\":1.5}"
        );
        AudioToolConverter converter = new AudioToolConverter(
            (command, workingDirectory, timeout, tailLines) -> new ProcessUtil.CommandResult(0, "", "")
        );

        assertThatThrownBy(() -> converter.speed(meta, params))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("output file not found");
    }

    @Test
    void mergeFailsWhenFfmpegReportsSuccessButOutputIsMissing() throws Exception {
        Path first = dir.resolve("first.mp3");
        Path second = dir.resolve("second.mp3");
        Files.writeString(first, "not real audio");
        Files.writeString(second, "not real audio");
        JobMeta meta = meta(TaskType.AUDIO_MERGE, List.of(first, second), dir.resolve("merged.mp3"));
        ToolParams params = ToolParams.fromJson(
            new ObjectMapper(),
            TaskType.AUDIO_MERGE,
            "{\"outputFormat\":\"mp3\"}"
        );
        AudioToolConverter converter = new AudioToolConverter(
            (command, workingDirectory, timeout, tailLines) -> new ProcessUtil.CommandResult(0, "", "")
        );

        assertThatThrownBy(() -> converter.merge(meta, params))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("output file not found");
    }

    private JobMeta meta(TaskType taskType, List<Path> inputPaths, Path outputPath) {
        List<InputFileMeta> inputs = inputPaths.stream()
            .map(inputPath -> {
                InputFileMeta input = new InputFileMeta();
                input.setOriginalFilename(inputPath.getFileName().toString());
                input.setSanitizedFilename(inputPath.getFileName().toString());
                input.setPath(inputPath.toString());
                return input;
            })
            .toList();

        JobMeta meta = new JobMeta();
        meta.setJobId("job-audio");
        meta.setTaskType(taskType);
        meta.setInputFiles(inputs);
        meta.setOutputPath(outputPath.toString());
        meta.setResultMode(JobResultMode.SINGLE_FILE);
        return meta;
    }
}
