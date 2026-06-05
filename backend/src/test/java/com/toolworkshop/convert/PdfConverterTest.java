package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.TaskType;
import com.toolworkshop.model.ToolParams;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;

class PdfConverterTest {
    @TempDir
    Path tempDir;

    private final PdfConverter converter = new PdfConverter();

    @Test
    void pdfToImagesRendersPagesIntoZip() throws Exception {
        Path input = writePdf("source.pdf", 2);
        Path output = tempDir.resolve("nested").resolve("pages.zip");
        JobMeta meta = meta(List.of(input), output);
        ToolParams params = ToolParams.fromJson(
            new com.fasterxml.jackson.databind.ObjectMapper(),
            TaskType.PDF_TO_IMAGES,
            "{\"dpi\":72}"
        );

        converter.pdfToImages(meta, params);

        assertThat(zipEntries(output)).containsExactly("page-001.png", "page-002.png");
    }

    @Test
    void pdfToImagesKeepsSecondOrderDuplicateMultiPdfBaseNamesDistinctAndDeterministic() throws Exception {
        Path firstDir = Files.createDirectories(tempDir.resolve("first"));
        Path secondDir = Files.createDirectories(tempDir.resolve("second"));
        Path thirdDir = Files.createDirectories(tempDir.resolve("third"));
        Path first = writePdf(firstDir.resolve("source.pdf"), 1);
        Path second = writePdf(secondDir.resolve("source-002.pdf"), 1);
        Path third = writePdf(thirdDir.resolve("source.pdf"), 1);
        Path output = tempDir.resolve("pages.zip");
        JobMeta meta = meta(List.of(first, second, third), output);
        ToolParams params = ToolParams.fromJson(
            new com.fasterxml.jackson.databind.ObjectMapper(),
            TaskType.PDF_TO_IMAGES,
            "{\"dpi\":72}"
        );

        converter.pdfToImages(meta, params);

        assertThat(zipEntries(output)).containsExactly(
            "source/page-001.png",
            "source-002/page-001.png",
            "source-003/page-001.png"
        );
    }

    private Path writePdf(String fileName, int pages) throws Exception {
        return writePdf(tempDir.resolve(fileName), pages);
    }

    private Path writePdf(Path path, int pages) throws Exception {
        try (PDDocument document = new PDDocument()) {
            for (int i = 0; i < pages; i++) {
                document.addPage(new PDPage());
            }
            document.save(path.toFile());
        }
        return path;
    }

    private List<String> zipEntries(Path zipPath) throws Exception {
        try (ZipInputStream zip = new ZipInputStream(java.nio.file.Files.newInputStream(zipPath))) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            java.util.zip.ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry.getName());
                zip.closeEntry();
            }
            return entries;
        }
    }

    private JobMeta meta(List<Path> inputs, Path output) {
        JobMeta meta = new JobMeta();
        meta.setInputFiles(inputs.stream()
            .map(path -> {
                InputFileMeta input = new InputFileMeta();
                input.setOriginalFilename(path.getFileName().toString());
                input.setSanitizedFilename(path.getFileName().toString());
                input.setPath(path.toString());
                return input;
            })
            .toList());
        meta.setOutputPath(output.toString());
        meta.setResultMode(JobResultMode.ZIP);
        meta.setParams(Map.of());
        return meta;
    }
}
