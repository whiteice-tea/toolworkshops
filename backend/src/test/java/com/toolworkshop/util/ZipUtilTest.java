package com.toolworkshop.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZipUtilTest {
    @TempDir
    Path tempDir;

    @Test
    void createsZipWithDeterministicEntryNamesAndContent() throws Exception {
        Path first = writeFile("first.txt", "first content");
        Path second = writeFile("second.txt", "second content");
        Path output = tempDir.resolve("result.zip");

        Map<String, Path> entries = new LinkedHashMap<>();
        entries.put("alpha.txt", first);
        entries.put("nested/beta.txt", second);

        ZipUtil.createZip(output, entries);

        assertThat(readZip(output))
            .containsExactly(
                Map.entry("alpha.txt", "first content"),
                Map.entry("nested/beta.txt", "second content")
            );
    }

    @Test
    void normalizesBackslashesAndLeadingSlashes() throws Exception {
        Path source = writeFile("source.txt", "normalized");
        Path output = tempDir.resolve("result.zip");

        Map<String, Path> entries = new LinkedHashMap<>();
        entries.put("\\/nested\\file.txt", source);

        ZipUtil.createZip(output, entries);

        assertThat(readZip(output)).containsExactly(Map.entry("nested/file.txt", "normalized"));
    }

    @Test
    void rejectsPathTraversalEntries() throws Exception {
        Path source = writeFile("source.txt", "danger");
        Path output = tempDir.resolve("result.zip");

        assertThatThrownBy(() -> ZipUtil.createZip(output, Map.of("../escape.txt", source)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dangerous");
    }

    @Test
    void rejectsBackslashPathTraversalEntries() throws Exception {
        Path source = writeFile("source.txt", "danger");
        Path output = tempDir.resolve("result.zip");

        assertThatThrownBy(() -> ZipUtil.createZip(output, Map.of("..\\escape.txt", source)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dangerous");
    }

    @Test
    void rejectsWindowsDriveQualifiedEntries() throws Exception {
        Path source = writeFile("source.txt", "danger");
        Path output = tempDir.resolve("result.zip");

        assertThatThrownBy(() -> ZipUtil.createZip(output, Map.of("C:/escape.txt", source)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dangerous");
        assertThatThrownBy(() -> ZipUtil.createZip(output, Map.of("C:\\escape.txt", source)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dangerous");
    }

    @Test
    void rejectsBlankEntryNames() throws Exception {
        Path source = writeFile("source.txt", "blank");
        Path output = tempDir.resolve("result.zip");

        assertThatThrownBy(() -> ZipUtil.createZip(output, Map.of(" ", source)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("blank");
    }

    @Test
    void rejectsEntryNamesThatNormalizeToBlank() throws Exception {
        Path source = writeFile("source.txt", "blank");
        Path output = tempDir.resolve("result.zip");

        assertThatThrownBy(() -> ZipUtil.createZip(output, Map.of("/", source)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("blank");
    }

    @Test
    void createsParentOutputDirectoryWhenMissing() throws Exception {
        Path source = writeFile("source.txt", "parent");
        Path output = tempDir.resolve("missing").resolve("parent").resolve("result.zip");

        ZipUtil.createZip(output, Map.of("source.txt", source));

        assertThat(output).exists();
        assertThat(readZip(output)).containsExactly(Map.entry("source.txt", "parent"));
    }

    private Path writeFile(String fileName, String content) throws IOException {
        Path path = tempDir.resolve(fileName);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path;
    }

    private Map<String, String> readZip(Path path) throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(path))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return entries;
    }
}
