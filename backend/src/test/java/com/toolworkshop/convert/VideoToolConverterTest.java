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

class VideoToolConverterTest {

    @TempDir
    Path dir;

    @Test
    void reverseFailsWhenFfmpegReportsSuccessButOutputIsMissing() throws Exception {
        Path input = dir.resolve("input.mp4");
        Files.writeString(input, "not a real video");
        JobMeta meta = meta(TaskType.VIDEO_REVERSE, input, dir.resolve("output.mp4"));
        ToolParams params = ToolParams.fromJson(
            new ObjectMapper(),
            TaskType.VIDEO_REVERSE,
            "{\"outputFormat\":\"mp4\",\"keepAudio\":false}"
        );
        VideoToolConverter converter = new VideoToolConverter(
            (command, workingDirectory, timeout, tailLines) -> new ProcessUtil.CommandResult(0, "", "")
        );

        assertThatThrownBy(() -> converter.reverse(meta, params))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("output file not found");
    }

    private JobMeta meta(TaskType taskType, Path inputPath, Path outputPath) {
        InputFileMeta input = new InputFileMeta();
        input.setOriginalFilename(inputPath.getFileName().toString());
        input.setSanitizedFilename(inputPath.getFileName().toString());
        input.setPath(inputPath.toString());

        JobMeta meta = new JobMeta();
        meta.setJobId("job-video");
        meta.setTaskType(taskType);
        meta.setInputFiles(List.of(input));
        meta.setOutputPath(outputPath.toString());
        meta.setResultMode(JobResultMode.SINGLE_FILE);
        return meta;
    }
}
