package com.tis.tenderintelligence.validation;

import com.tis.tenderintelligence.model.DocumentFormat;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FileTypeDetectorTest {

    private final FileTypeDetector detector = new FileTypeDetector();

    @Test
    void detectsPdfFromMagicBytes() throws IOException {
        byte[] pdfBytes = "%PDF-1.7\n%sample".getBytes(StandardCharsets.US_ASCII);

        Optional<DocumentFormat> result = detector.detectFormat(new ByteArrayInputStream(pdfBytes));

        assertThat(result).contains(DocumentFormat.PDF);
    }

    @Test
    void detectsXlsxFromOoxmlSpreadsheetEntries() throws IOException {
        byte[] xlsxBytes = createZipWithEntries("[Content_Types].xml", "xl/workbook.xml");

        Optional<DocumentFormat> result = detector.detectFormat(new ByteArrayInputStream(xlsxBytes));

        assertThat(result).contains(DocumentFormat.XLSX);
    }

    @Test
    void rejectsPlainZipOrDocxContainerAsXlsx() throws IOException {
        byte[] plainZip = createZipWithEntries("readme.txt");
        byte[] docxLikeZip = createZipWithEntries("[Content_Types].xml", "word/document.xml");

        assertThat(detector.detectFormat(new ByteArrayInputStream(plainZip))).isEmpty();
        assertThat(detector.detectFormat(new ByteArrayInputStream(docxLikeZip))).isEmpty();
    }

    @Test
    void detectsXlsFromOle2MagicHeader() throws IOException {
        byte[] ole2Header = new byte[]{
                (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1,
                0x00, 0x00
        };

        Optional<DocumentFormat> result = detector.detectFormat(new ByteArrayInputStream(ole2Header));

        assertThat(result).contains(DocumentFormat.XLS);
    }

    @Test
    void returnsEmptyForPlainTextOrTruncatedHeader() throws IOException {
        byte[] textBytes = "Not a valid tender file".getBytes(StandardCharsets.UTF_8);

        assertThat(detector.detectFormat(new ByteArrayInputStream(textBytes))).isEmpty();
        assertThat(detector.detectFormat(new ByteArrayInputStream(new byte[]{0x25, 0x50}))).isEmpty();
    }

    @Test
    void returnsEmptyForTruncatedZipContainerHeader() throws IOException {
        byte[] truncatedZip = new byte[]{0x50, 0x4B, 0x03, 0x04, 0x00, 0x01};

        assertThat(detector.detectFormat(new ByteArrayInputStream(truncatedZip))).isEmpty();
    }

    private byte[] createZipWithEntries(String... entryNames) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String entryName : entryNames) {
                zip.putNextEntry(new ZipEntry(entryName));
                zip.write("<xml/>".getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
}
