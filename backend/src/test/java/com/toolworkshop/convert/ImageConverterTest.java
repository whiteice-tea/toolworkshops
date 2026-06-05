package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.ToolParams;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ImageConverterTest {
    @TempDir
    Path tempDir;

    private final ImageConverter converter = new ImageConverter();

    @Test
    void resizeWritesSingleFileWithExpectedDimensions() throws Exception {
        Path input = writeImage("wide.png", 40, 20, Color.RED);
        Path output = tempDir.resolve("missing").resolve("resized.png");
        JobMeta meta = meta(List.of(input), output, JobResultMode.SINGLE_FILE);
        ToolParams params = ToolParams.fromJson(
            new com.fasterxml.jackson.databind.ObjectMapper(),
            com.toolworkshop.model.TaskType.IMAGE_RESIZE,
            "{\"width\":20,\"height\":20,\"keepRatio\":true,\"outputFormat\":\"png\"}"
        );

        converter.resize(meta, params);

        BufferedImage resized = ImageIO.read(output.toFile());
        assertThat(resized.getWidth()).isEqualTo(20);
        assertThat(resized.getHeight()).isEqualTo(10);
    }

    @Test
    void resizeZipKeepsSecondOrderDuplicateBaseNamesDistinctAndDeterministic() throws Exception {
        Path firstDir = Files.createDirectories(tempDir.resolve("first"));
        Path secondDir = Files.createDirectories(tempDir.resolve("second"));
        Path thirdDir = Files.createDirectories(tempDir.resolve("third"));
        Path first = writeImage(firstDir.resolve("source.png"), 40, 20, Color.RED);
        Path second = writeImage(secondDir.resolve("source-002.png"), 30, 20, Color.BLUE);
        Path third = writeImage(thirdDir.resolve("source.png"), 20, 20, Color.GREEN);
        Path output = tempDir.resolve("resized.zip");
        JobMeta meta = meta(List.of(first, second, third), output, JobResultMode.ZIP);
        ToolParams params = ToolParams.fromJson(
            new com.fasterxml.jackson.databind.ObjectMapper(),
            com.toolworkshop.model.TaskType.IMAGE_RESIZE,
            "{\"width\":20,\"outputFormat\":\"png\"}"
        );

        converter.resize(meta, params);

        assertThat(zipEntries(output)).containsExactly("source.png", "source-002.png", "source-003.png");
    }

    @Test
    void imagesToPdfCreatesReadablePdfWithOnePagePerImage() throws Exception {
        Path first = writeImage("first.png", 30, 20, Color.BLUE);
        Path second = writeImage("second.png", 20, 30, Color.GREEN);
        Path output = tempDir.resolve("nested").resolve("images.pdf");
        JobMeta meta = meta(List.of(first, second), output, JobResultMode.SINGLE_FILE);
        ToolParams params = ToolParams.fromJson(
            new com.fasterxml.jackson.databind.ObjectMapper(),
            com.toolworkshop.model.TaskType.IMAGES_TO_PDF,
            "{\"pageSize\":\"LETTER\",\"orientation\":\"landscape\",\"marginMm\":5,\"order\":[1,0]}"
        );

        converter.imagesToPdf(meta, params);

        try (PDDocument document = Loader.loadPDF(output.toFile())) {
            assertThat(document.getNumberOfPages()).isEqualTo(2);
        }
    }

    private Path writeImage(String fileName, int width, int height, Color color) throws Exception {
        return writeImage(tempDir.resolve(fileName), width, height, color);
    }

    private Path writeImage(Path path, int width, int height, Color color) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(color);
            graphics.fillRect(0, 0, width, height);
        } finally {
            graphics.dispose();
        }
        ImageIO.write(image, "png", path.toFile());
        return path;
    }

    private List<String> zipEntries(Path zipPath) throws Exception {
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(zipPath))) {
            List<String> entries = new ArrayList<>();
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry.getName());
                zip.closeEntry();
            }
            return entries;
        }
    }

    private JobMeta meta(List<Path> inputs, Path output, JobResultMode resultMode) {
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
        meta.setResultMode(resultMode);
        meta.setParams(Map.of());
        return meta;
    }
}
