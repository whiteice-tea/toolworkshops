package com.toolworkshop.convert;

import com.toolworkshop.model.InputFileMeta;
import com.toolworkshop.model.JobMeta;
import com.toolworkshop.model.ToolParams;
import com.toolworkshop.util.FileUtil;
import com.toolworkshop.util.ZipUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class PdfConverter {

    public void pdfToImages(JobMeta meta, ToolParams params) throws IOException {
        Path outputPath = Path.of(meta.getOutputPath());
        ensureParent(outputPath);
        Path workDir = outputPath.getParent().resolve("pdf-to-images-work");
        FileUtil.ensureDirectory(workDir);

        Map<String, Path> entries = new LinkedHashMap<>();
        Set<String> usedPrefixes = new HashSet<>();
        boolean multiPdf = meta.getInputFiles().size() > 1;
        int pdfIndex = 1;
        for (InputFileMeta input : meta.getInputFiles()) {
            renderPages(
                Path.of(input.getPath()),
                workDir,
                entries,
                uniquePrefix(entryPrefix(input, pdfIndex, multiPdf), usedPrefixes),
                params
            );
            pdfIndex++;
        }

        ZipUtil.createZip(outputPath, entries);
    }

    private void renderPages(Path pdfPath, Path workDir, Map<String, Path> entries,
                             String entryPrefix, ToolParams params) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, params.getDpi(), ImageType.RGB);
                String pageName = String.format("page-%03d.png", pageIndex + 1);
                String entryName = entryPrefix == null ? pageName : entryPrefix + "/" + pageName;
                Path output = workDir.resolve(entryName.replace('/', '-'));
                ImageIO.write(image, "png", output.toFile());
                entries.put(entryName, output);
            }
        }
    }

    // Future embedded-image extraction can share PDF loading and deterministic naming here.
    @SuppressWarnings("unused")
    private void extractEmbeddedImages(JobMeta meta, ToolParams params) {
        throw new UnsupportedOperationException("Embedded image extraction is not implemented yet");
    }

    private String entryPrefix(InputFileMeta input, int pdfIndex, boolean multiPdf) {
        if (!multiPdf) {
            return null;
        }
        String name = input.getSanitizedFilename();
        if (name == null || name.isBlank()) {
            name = input.getOriginalFilename();
        }
        String baseName = FileUtil.sanitizeFileName(FileUtil.baseName(name));
        if (baseName.isBlank() || "upload".equals(baseName)) {
            return String.format("pdf-%03d", pdfIndex);
        }
        return baseName;
    }

    private String uniquePrefix(String prefix, Set<String> usedPrefixes) {
        if (prefix == null) {
            return null;
        }
        String candidate = prefix;
        int suffix = 2;
        while (usedPrefixes.contains(candidate)) {
            candidate = prefix + "-" + String.format("%03d", suffix);
            suffix++;
        }
        usedPrefixes.add(candidate);
        return candidate;
    }

    private void ensureParent(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            FileUtil.ensureDirectory(parent);
        }
    }
}
