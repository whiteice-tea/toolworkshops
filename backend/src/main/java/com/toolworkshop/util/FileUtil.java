package com.toolworkshop.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Set;

public final class FileUtil {

    private FileUtil() {
    }

    public static String sanitizeFileName(String original) {
        if (original == null || original.isBlank()) {
            return "upload";
        }
        String fileName = Paths.get(original).getFileName().toString();
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public static String extensionLower(String fileName) {
        if (fileName == null) {
            return "";
        }
        int idx = fileName.lastIndexOf('.');
        if (idx < 0 || idx == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(idx).toLowerCase();
    }

    public static String baseName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "result";
        }
        int idx = fileName.lastIndexOf('.');
        if (idx <= 0) {
            return fileName;
        }
        return fileName.substring(0, idx);
    }

    public static boolean isAllowedExtension(String extension, Set<String> whitelist) {
        return extension != null && whitelist.contains(extension.toLowerCase());
    }

    public static void ensureDirectory(Path path) throws IOException {
        Files.createDirectories(path);
    }

    public static void deleteRecursively(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try {
            Files.walk(path)
                .sorted(Comparator.reverseOrder())
                .forEach(current -> {
                    try {
                        Files.deleteIfExists(current);
                    } catch (IOException ignored) {
                        // best effort cleanup
                    }
                });
        } catch (IOException ignored) {
            // best effort cleanup
        }
    }
}
