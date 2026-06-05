package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ProcessUtil;
import com.toolworkshop.util.ZipUtil;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class VideoToolConverter {

    private static final int TAIL_LINES = 80;
    private final FfmpegProcessRunner processRunner;

    public VideoToolConverter() {
        this(ProcessUtil::run);
    }

    VideoToolConverter(FfmpegProcessRunner processRunner) {
        this.processRunner = processRunner;
    }

    public void reverse(JobMeta meta, ToolParams params) throws Exception {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);

        if (meta.getResultMode() == JobResultMode.ZIP) {
            Path workDir = workingDirectory(outputPath).resolve("video-reverse-work");
            FileUtil.ensureDirectory(workDir);
            Map<String, Path> entries = new LinkedHashMap<>();
            Set<String> usedEntryNames = new HashSet<>();
            int index = 1;
            for (InputFileMeta input : meta.getInputFiles()) {
                String entryName = uniqueName(outputBaseName(input, index), params.getOutputFormat(), usedEntryNames);
                Path rendered = workDir.resolve(String.format("%03d-%s", index, entryName));
                runReverse(input, rendered, params);
                entries.put(entryName, rendered);
                index++;
            }
            ZipUtil.createZip(outputPath, entries);
            return;
        }

        runReverse(firstInput(meta), outputPath, params);
    }

    private void runReverse(InputFileMeta input, Path outputPath, ToolParams params) throws Exception {
        ensureParent(outputPath);
        ProcessUtil.CommandResult result = processRunner.run(
            FfmpegConverter.videoReverseCommand(Path.of(input.getPath()), outputPath, params.isKeepAudio(), "medium"),
            workingDirectory(outputPath),
            Duration.ofHours(2),
            TAIL_LINES
        );
        if (result.exitCode() != 0) {
            throw new RuntimeException("Video reverse failed: " + result.summary());
        }
        if (!Files.isRegularFile(outputPath)) {
            throw new RuntimeException("Video reverse failed: output file not found");
        }
    }

    private InputFileMeta firstInput(JobMeta meta) {
        if (meta.getInputFiles().isEmpty()) {
            throw new IllegalArgumentException("At least one input file is required");
        }
        return meta.getInputFiles().get(0);
    }

    private String outputBaseName(InputFileMeta input, int index) {
        String name = input.getSanitizedFilename();
        if (name == null || name.isBlank()) {
            name = input.getOriginalFilename();
        }
        String base = FileUtil.sanitizeFileName(FileUtil.baseName(name));
        if (base.isBlank() || "upload".equals(base)) {
            return String.format("video-%03d", index);
        }
        return base;
    }

    private String uniqueName(String baseName, String extension, Set<String> usedEntryNames) {
        String candidate = baseName + "." + extension;
        int suffix = 2;
        while (usedEntryNames.contains(candidate)) {
            candidate = baseName + "-" + String.format("%03d", suffix) + "." + extension;
            suffix++;
        }
        usedEntryNames.add(candidate);
        return candidate;
    }

    private Path workingDirectory(Path outputPath) {
        Path parent = outputPath.getParent();
        return parent == null ? Path.of(".") : parent;
    }

    private void ensureParent(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            FileUtil.ensureDirectory(parent);
        }
    }
}
