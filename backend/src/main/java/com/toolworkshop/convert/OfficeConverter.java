package com.toolworkshop.convert;

import com.toolworkshop.util.ProcessUtil;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;

@Component
public class OfficeConverter {

    private static final int TAIL_LINES = 60;

    public void convertDocToPdf(Path inputPath, Path outputPath) throws Exception {
        Path jobDir = outputPath.getParent();
        List<String> command = List.of(
            "soffice",
            "--headless",
            "--nologo",
            "--nofirststartwizard",
            "--convert-to",
            "pdf:writer_pdf_Export",
            "--outdir",
            jobDir.toString(),
            inputPath.toString()
        );

        ProcessUtil.CommandResult result = ProcessUtil.run(command, jobDir, Duration.ofMinutes(20), TAIL_LINES);
        if (result.exitCode() != 0) {
            throw new RuntimeException("DOC/DOCX -> PDF failed: " + result.summary());
        }

        Path generated = jobDir.resolve(replaceExt(inputPath.getFileName().toString(), "pdf"));
        if (!Files.exists(generated)) {
            throw new RuntimeException("DOC/DOCX -> PDF failed: output file not found");
        }

        Files.move(generated, outputPath, StandardCopyOption.REPLACE_EXISTING);
    }

    public void convertPdfToDocx(Path inputPath, Path outputPath) throws Exception {
        Path jobDir = outputPath.getParent();
        Path generated = jobDir.resolve(replaceExt(inputPath.getFileName().toString(), "docx"));

        ProcessUtil.CommandResult officeResult = runOfficeConvert(jobDir, inputPath, "docx:MS Word 2007 XML");
        if (officeResult.exitCode() != 0 || !Files.exists(generated)) {
            // Fallback: some PDFs only work with plain "docx" filter.
            officeResult = runOfficeConvert(jobDir, inputPath, "docx");
        }

        if (officeResult.exitCode() == 0 && Files.exists(generated)) {
            Files.move(generated, outputPath, StandardCopyOption.REPLACE_EXISTING);
            return;
        }

        if (Files.exists(outputPath)) {
            Files.delete(outputPath);
        }
        ProcessUtil.CommandResult pyResult = runPdf2DocxConvert(jobDir, inputPath, outputPath);
        if (pyResult.exitCode() != 0 || !Files.exists(outputPath)) {
            throw new RuntimeException(
                "PDF->DOCX conversion failed. LibreOffice: " + officeResult.summary()
                    + " | pdf2docx: " + pyResult.summary()
            );
        }
    }

    private ProcessUtil.CommandResult runOfficeConvert(Path jobDir, Path inputPath, String convertTo)
        throws Exception {
        List<String> command = List.of(
            "soffice",
            "--headless",
            "--nologo",
            "--nofirststartwizard",
            "--convert-to",
            convertTo,
            "--outdir",
            jobDir.toString(),
            inputPath.toString()
        );
        return ProcessUtil.run(command, jobDir, Duration.ofMinutes(20), TAIL_LINES);
    }

    private ProcessUtil.CommandResult runPdf2DocxConvert(Path jobDir, Path inputPath, Path outputPath)
        throws Exception {
        List<String> command = List.of(
            "python3",
            "-c",
            "from pdf2docx import Converter; import sys; "
                + "cv = Converter(sys.argv[1]); cv.convert(sys.argv[2]); cv.close()",
            inputPath.toString(),
            outputPath.toString()
        );
        return ProcessUtil.run(command, jobDir, Duration.ofMinutes(25), TAIL_LINES);
    }

    private String replaceExt(String fileName, String ext) {
        int idx = fileName.lastIndexOf('.');
        if (idx < 0) {
            return fileName + "." + ext;
        }
        return fileName.substring(0, idx + 1) + ext;
    }
}
