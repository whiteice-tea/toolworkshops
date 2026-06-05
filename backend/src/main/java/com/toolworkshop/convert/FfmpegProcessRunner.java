package com.toolworkshop.convert;

import com.toolworkshop.util.ProcessUtil;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

@FunctionalInterface
interface FfmpegProcessRunner {
    ProcessUtil.CommandResult run(List<String> command, Path workingDirectory, Duration timeout, int tailLines)
        throws Exception;
}
