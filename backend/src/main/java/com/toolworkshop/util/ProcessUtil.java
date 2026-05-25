package com.toolworkshop.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class ProcessUtil {

    private ProcessUtil() {
    }

    public static CommandResult run(List<String> command, Path workingDirectory, Duration timeout, int tailLines)
        throws IOException, InterruptedException {

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(workingDirectory.toFile());
        processBuilder.environment().putIfAbsent("LANG", "zh_CN.UTF-8");
        processBuilder.environment().putIfAbsent("LC_ALL", "zh_CN.UTF-8");
        processBuilder.environment().putIfAbsent("TZ", "Asia/Shanghai");

        Process process = processBuilder.start();
        StreamTail stdoutTail = new StreamTail(process.getInputStream(), tailLines);
        StreamTail stderrTail = new StreamTail(process.getErrorStream(), tailLines);

        stdoutTail.start();
        stderrTail.start();

        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("Command timed out: " + String.join(" ", command));
        }

        stdoutTail.join();
        stderrTail.join();

        return new CommandResult(process.exitValue(), stdoutTail.joined(), stderrTail.joined());
    }

    public record CommandResult(int exitCode, String stdoutTail, String stderrTail) {
        public String summary() {
            StringBuilder sb = new StringBuilder();
            if (stderrTail != null && !stderrTail.isBlank()) {
                sb.append("stderr: ").append(stderrTail);
            }
            if (stdoutTail != null && !stdoutTail.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(" | ");
                }
                sb.append("stdout: ").append(stdoutTail);
            }
            return sb.toString();
        }
    }

    private static class StreamTail extends Thread {
        private final InputStream inputStream;
        private final int maxLines;
        private final Deque<String> lines = new ArrayDeque<>();

        private StreamTail(InputStream inputStream, int maxLines) {
            this.inputStream = inputStream;
            this.maxLines = Math.max(1, maxLines);
            setDaemon(true);
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (lines.size() >= maxLines) {
                        lines.removeFirst();
                    }
                    lines.addLast(line);
                }
            } catch (IOException ignored) {
                // ignore stream read errors
            }
        }

        private String joined() {
            return String.join("\n", lines);
        }
    }
}
