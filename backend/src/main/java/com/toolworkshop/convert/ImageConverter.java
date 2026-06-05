package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.JobResultMode;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ZipUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class ImageConverter {

    private static final float POINTS_PER_MM = 72f / 25.4f;

    public void resize(JobMeta meta, ToolParams params) throws IOException {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);

        if (meta.getResultMode() == JobResultMode.ZIP) {
            Path workDir = outputPath.getParent().resolve("image-resize-work");
            FileUtil.ensureDirectory(workDir);
            Map<String, Path> entries = new LinkedHashMap<>();
            Set<String> usedEntryNames = new HashSet<>();
            int index = 1;
            for (InputFileMeta input : meta.getInputFiles()) {
                String entryName = uniqueName(outputBaseName(input, index), params.getOutputFormat(), usedEntryNames);
                Path rendered = workDir.resolve(String.format("%03d-%s", index, entryName));
                resizeOne(Path.of(input.getPath()), rendered, params);
                entries.put(entryName, rendered);
                index++;
            }
            ZipUtil.createZip(outputPath, entries);
            return;
        }

        InputFileMeta input = firstInput(meta);
        resizeOne(Path.of(input.getPath()), outputPath, params);
    }

    public void imagesToPdf(JobMeta meta, ToolParams params) throws IOException {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);

        try (PDDocument document = new PDDocument()) {
            for (InputFileMeta input : orderedInputs(meta, params)) {
                BufferedImage image = readImage(Path.of(input.getPath()));
                PDRectangle pageSize = pageSize(params);
                PDPage page = new PDPage(pageSize);
                document.addPage(page);

                PDImageXObject pdfImage = LosslessFactory.createFromImage(document, image);
                float margin = params.getMarginMm() * POINTS_PER_MM;
                float availableWidth = Math.max(1f, pageSize.getWidth() - (margin * 2));
                float availableHeight = Math.max(1f, pageSize.getHeight() - (margin * 2));
                float scale = Math.min(availableWidth / image.getWidth(), availableHeight / image.getHeight());
                float drawWidth = image.getWidth() * scale;
                float drawHeight = image.getHeight() * scale;
                float x = (pageSize.getWidth() - drawWidth) / 2;
                float y = (pageSize.getHeight() - drawHeight) / 2;

                try (var content = new org.apache.pdfbox.pdmodel.PDPageContentStream(document, page)) {
                    content.drawImage(pdfImage, x, y, drawWidth, drawHeight);
                }
            }
            document.save(outputPath.toFile());
        }
    }

    private void resizeOne(Path inputPath, Path outputPath, ToolParams params) throws IOException {
        ensureParent(outputPath);
        BufferedImage input = readImage(inputPath);
        int[] size = targetSize(input.getWidth(), input.getHeight(), params);
        BufferedImage output = new BufferedImage(size[0], size[1], imageType(params.getOutputFormat(), input));

        Graphics2D graphics = output.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            if (output.getType() == BufferedImage.TYPE_INT_RGB) {
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, size[0], size[1]);
            }
            graphics.drawImage(input, 0, 0, size[0], size[1], null);
        } finally {
            graphics.dispose();
        }

        writeImage(output, params.getOutputFormat(), params.getQuality(), outputPath);
    }

    private BufferedImage readImage(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new IOException("Unsupported or unreadable image: " + path.getFileName());
        }
        return image;
    }

    private int[] targetSize(int sourceWidth, int sourceHeight, ToolParams params) {
        Integer width = params.getWidth();
        Integer height = params.getHeight();
        if (!params.isKeepRatio()) {
            return new int[] {width == null ? sourceWidth : width, height == null ? sourceHeight : height};
        }
        if (width != null && height != null) {
            double scale = Math.min((double) width / sourceWidth, (double) height / sourceHeight);
            return scaled(sourceWidth, sourceHeight, scale);
        }
        if (width != null) {
            return scaled(sourceWidth, sourceHeight, (double) width / sourceWidth);
        }
        return scaled(sourceWidth, sourceHeight, (double) height / sourceHeight);
    }

    private int[] scaled(int sourceWidth, int sourceHeight, double scale) {
        return new int[] {
            Math.max(1, (int) Math.round(sourceWidth * scale)),
            Math.max(1, (int) Math.round(sourceHeight * scale))
        };
    }

    private int imageType(String format, BufferedImage input) {
        if ("jpg".equals(format)) {
            return BufferedImage.TYPE_INT_RGB;
        }
        return input.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
    }

    private void writeImage(BufferedImage image, String rawFormat, int quality, Path outputPath) throws IOException {
        String format = "jpg".equals(rawFormat) ? "jpeg" : rawFormat.toLowerCase(Locale.ROOT);
        ImageWriter writer = ImageIO.getImageWritersByFormatName(format).hasNext()
            ? ImageIO.getImageWritersByFormatName(format).next()
            : null;
        if (writer == null) {
            throw new IOException("No ImageIO writer available for format: " + rawFormat);
        }

        try (ImageOutputStream output = ImageIO.createImageOutputStream(outputPath.toFile())) {
            writer.setOutput(output);
            ImageWriteParam writeParam = writer.getDefaultWriteParam();
            if (writeParam.canWriteCompressed()) {
                writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                writeParam.setCompressionQuality(Math.max(0.01f, Math.min(1f, quality / 100f)));
            }
            writer.write(null, new IIOImage(image, null, null), writeParam);
        } finally {
            writer.dispose();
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

    private PDRectangle pageSize(ToolParams params) {
        PDRectangle rectangle = "LETTER".equals(params.getPageSize()) ? PDRectangle.LETTER : PDRectangle.A4;
        if ("landscape".equals(params.getOrientation())) {
            return new PDRectangle(rectangle.getHeight(), rectangle.getWidth());
        }
        return rectangle;
    }

    private String outputBaseName(InputFileMeta input, int index) {
        String name = input.getSanitizedFilename();
        if (name == null || name.isBlank()) {
            name = input.getOriginalFilename();
        }
        String base = FileUtil.sanitizeFileName(FileUtil.baseName(name));
        if (base.isBlank() || "upload".equals(base)) {
            return String.format("image-%03d", index);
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

    private InputFileMeta firstInput(JobMeta meta) {
        if (meta.getInputFiles().isEmpty()) {
            throw new IllegalArgumentException("At least one input file is required");
        }
        return meta.getInputFiles().get(0);
    }

    private void ensureParent(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            FileUtil.ensureDirectory(parent);
        }
    }
}
