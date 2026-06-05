package com.toolworkshop.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ZipUtil {

    private ZipUtil() {
    }

    public static void createZip(Path outputPath, Map<String, Path> entries) throws IOException {
        Objects.requireNonNull(outputPath, "outputPath");
        Objects.requireNonNull(entries, "entries");

        Path parent = outputPath.getParent();
        if (parent != null) {
            FileUtil.ensureDirectory(parent);
        }

        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(outputPath))) {
            for (Map.Entry<String, Path> entry : entries.entrySet()) {
                String entryName = normalizeEntryName(entry.getKey());
                zip.putNextEntry(new ZipEntry(entryName));
                Files.copy(entry.getValue(), zip);
                zip.closeEntry();
            }
        }
    }

    private static String normalizeEntryName(String entryName) {
        if (entryName == null) {
            throw new IllegalArgumentException("ZIP entry name is dangerous or blank");
        }

        String normalized = entryName.replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }

        if (normalized.isBlank() || hasWindowsDrivePrefix(normalized) || hasTraversalSegment(normalized)) {
            throw new IllegalArgumentException("ZIP entry name is dangerous or blank: " + entryName);
        }
        return normalized;
    }

    private static boolean hasWindowsDrivePrefix(String entryName) {
        return entryName.length() >= 2
            && Character.isLetter(entryName.charAt(0))
            && entryName.charAt(1) == ':';
    }

    private static boolean hasTraversalSegment(String entryName) {
        for (String segment : entryName.split("/")) {
            if (segment.equals("..")) {
                return true;
            }
        }
        return false;
    }
}
