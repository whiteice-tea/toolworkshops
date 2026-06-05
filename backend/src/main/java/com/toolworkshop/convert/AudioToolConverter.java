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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class AudioToolConverter {

    private static final int TAIL_LINES = 80;
    private final FfmpegProcessRunner processRunner;

    public AudioToolConverter() {
        this(ProcessUtil::run);
    }

    AudioToolConverter(FfmpegProcessRunner processRunner) {
        this.processRunner = processRunner;
    }

    public void speed(JobMeta meta, ToolParams params) throws Exception {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);

        if (meta.getResultMode() == JobResultMode.ZIP) {
            Path workDir = workingDirectory(outputPath).resolve("audio-speed-work");
            FileUtil.ensureDirectory(workDir);
            Map<String, Path> entries = new LinkedHashMap<>();
            Set<String> usedEntryNames = new HashSet<>();
            int index = 1;
            for (InputFileMeta input : meta.getInputFiles()) {
                String entryName = uniqueName(outputBaseName(input, index), params.getOutputFormat(), usedEntryNames);
                Path rendered = workDir.resolve(String.format("%03d-%s", index, entryName));
                runSpeed(input, rendered, params);
                entries.put(entryName, rendered);
                index++;
            }
            ZipUtil.createZip(outputPath, entries);
            return;
        }

        runSpeed(firstInput(meta), outputPath, params);
    }

    public void merge(JobMeta meta, ToolParams params) throws Exception {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);
        Path listFile = workingDirectory(outputPath).resolve("concat-list.txt");
        List<String> lines = new ArrayList<>();
        for (InputFileMeta input : orderedInputs(meta, params)) {
            lines.add("file '" + escapeConcatPath(Path.of(input.getPath()).toAbsolutePath().toString()) + "'");
        }
        Files.write(listFile, lines, StandardCharsets.UTF_8);

        List<String> command = List.of(
            "ffmpeg",
            "-y",
            "-f",
            "concat",
            "-safe",
            "0",
            "-i",
            listFile.toString(),
            "-c:a",
            codecFor(params.getOutputFormat()),
            outputPath.toString()
        );
        run(command, outputPath, "Audio merge failed", Duration.ofHours(1));
    }

    public void cut(JobMeta meta, ToolParams params) throws Exception {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);

        if (meta.getResultMode() == JobResultMode.ZIP) {
            Path workDir = workingDirectory(outputPath).resolve("audio-cut-work");
            FileUtil.ensureDirectory(workDir);
            Map<String, Path> entries = new LinkedHashMap<>();
            Set<String> usedEntryNames = new HashSet<>();
            int index = 1;
            for (InputFileMeta input : meta.getInputFiles()) {
                String entryName = uniqueName(outputBaseName(input, index), params.getOutputFormat(), usedEntryNames);
                Path rendered = workDir.resolve(String.format("%03d-%s", index, entryName));
                runCut(input, rendered, params);
                entries.put(entryName, rendered);
                index++;
            }
            ZipUtil.createZip(outputPath, entries);
            return;
        }

        runCut(firstInput(meta), outputPath, params);
    }

    private void runSpeed(InputFileMeta input, Path outputPath, ToolParams params) throws Exception {
        ensureParent(outputPath);
        List<String> command = List.of(
            "ffmpeg",
            "-y",
            "-i",
            input.getPath(),
            "-filter:a",
            FfmpegConverter.audioSpeedFilter(params.getSpeed()),
            outputPath.toString()
        );
        run(command, outputPath, "Audio speed failed", Duration.ofHours(1));
    }

    private void runCut(InputFileMeta input, Path outputPath, ToolParams params) throws Exception {
        ensureParent(outputPath);
        run(
            FfmpegConverter.audioCutCommand(
                Path.of(input.getPath()),
                outputPath,
                params.getStartSeconds(),
                params.getEndSeconds()
            ),
            outputPath,
            "Audio cut failed",
            Duration.ofHours(1)
        );
    }

    private void run(List<String> command, Path outputPath, String errorPrefix, Duration timeout) throws Exception {
        ProcessUtil.CommandResult result = processRunner.run(command, workingDirectory(outputPath), timeout, TAIL_LINES);
        if (result.exitCode() != 0) {
            throw new RuntimeException(errorPrefix + ": " + result.summary());
        }
        if (!Files.isRegularFile(outputPath)) {
            throw new RuntimeException(errorPrefix + ": output file not found");
        }
    }

    private List<InputFileMeta> orderedInputs(JobMeta meta, ToolParams params) {
        List<InputFileMeta> inputs = new ArrayList<>(meta.getInputFiles());
        if (params.getOrder() == null || params.getOrder().isEmpty()) {
            return inputs;
        }

        List<InputFileMeta> ordered = new ArrayList<>();
        boolean[] used = new boolean[inputs.size()];
        for (Integer index : params.getOrder()) {
            if (index != null && index >= 0 && index < inputs.size() && !used[index]) {
                ordered.add(inputs.get(index));
                used[index] = true;
            }
        }
        for (int i = 0; i < inputs.size(); i++) {
            if (!used[i]) {
                ordered.add(inputs.get(i));
            }
        }
        return ordered;
    }

    private InputFileMeta firstInput(JobMeta meta) {
        if (meta.getInputFiles().isEmpty()) {
            throw new IllegalArgumentException("At least one input file is required");
        }
        return meta.getInputFiles().get(0);
    }

    private String codecFor(String outputFormat) {
        return "wav".equals(outputFormat) ? "pcm_s16le" : "libmp3lame";
    }

    private String escapeConcatPath(String path) {
        return path.replace("'", "'\\''");
    }

    private String outputBaseName(InputFileMeta input, int index) {
        String name = input.getSanitizedFilename();
        if (name == null || name.isBlank()) {
            name = input.getOriginalFilename();
        }
        String base = FileUtil.sanitizeFileName(FileUtil.baseName(name));
        if (base.isBlank() || "upload".equals(base)) {
            return String.format("audio-%03d", index);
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
