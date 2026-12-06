package com.tis.tenderintelligence.validation;

import com.tis.tenderintelligence.config.UploadProperties;
import com.tis.tenderintelligence.dto.DocumentUploadResponse.DocumentMetadata;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.FileSizeExceededException;
import com.tis.tenderintelligence.exception.InvalidFileException;
import com.tis.tenderintelligence.exception.UnsupportedFileTypeException;
import com.tis.tenderintelligence.model.DocumentFormat;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileValidationServiceTest {

    private final UploadProperties properties = new UploadProperties(2048L, List.of("pdf", "xlsx", "xls"));
    private final FileValidationService validationService =
            new FileValidationService(properties, new FileTypeDetector());

    @Test
    void validatesPdfXlsxAndXlsSuccessfully() throws IOException {
        MockMultipartFile pdf = new MockMultipartFile(
                "file", "tender.pdf", "application/pdf", "%PDF-1.7\n%%EOF".getBytes(StandardCharsets.US_ASCII));
        MockMultipartFile xlsx = new MockMultipartFile(
                "file",
                "schedule.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                createValidXlsxBytes());
        MockMultipartFile xls = new MockMultipartFile(
                "file", "legacy.xls", "application/vnd.ms-excel", createOle2HeaderBytes());

        DocumentMetadata pdfMeta = validationService.validate(pdf);
        DocumentMetadata xlsxMeta = validationService.validate(xlsx);
        DocumentMetadata xlsMeta = validationService.validate(xls);

        assertThat(pdfMeta.format()).isEqualTo(DocumentFormat.PDF);
        assertThat(xlsxMeta.format()).isEqualTo(DocumentFormat.XLSX);
        assertThat(xlsMeta.format()).isEqualTo(DocumentFormat.XLS);
    }

    @Test
    void allowsGenericOctetStreamWhenExtensionAndSignatureMatch() {
        MockMultipartFile pdf = new MockMultipartFile(
                "file", "tender.pdf", "application/octet-stream", "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII));

        DocumentMetadata metadata = validationService.validate(pdf);

        assertThat(metadata.format()).isEqualTo(DocumentFormat.PDF);
        assertThat(metadata.originalFileName()).isEqualTo("tender.pdf");
    }

    @Test
    void rejectsMissingAndEmptyFiles() {
        MockMultipartFile empty = new MockMultipartFile("file", "tender.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> validationService.validate(null))
                .isInstanceOf(InvalidFileException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.MISSING_FILE);

        assertThatThrownBy(() -> validationService.validate(empty))
                .isInstanceOf(InvalidFileException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPTY_FILE);
    }

    @Test
    void rejectsOversizedFile() {
        byte[] oversized = new byte[2049];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.US_ASCII), 0, oversized, 0, 5);
        MockMultipartFile file = new MockMultipartFile("file", "large.pdf", "application/pdf", oversized);

        assertThatThrownBy(() -> validationService.validate(file))
                .isInstanceOf(FileSizeExceededException.class);
    }

    @Test
    void rejectsBlankAndPathTraversalFilenames() {
        byte[] pdf = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile blankName = new MockMultipartFile("file", "   ", "application/pdf", pdf);
        MockMultipartFile traversal = new MockMultipartFile("file", "../secret.pdf", "application/pdf", pdf);
        MockMultipartFile slash = new MockMultipartFile("file", "dir/tender.pdf", "application/pdf", pdf);
        MockMultipartFile backslash = new MockMultipartFile("file", "dir\\tender.pdf", "application/pdf", pdf);

        for (MockMultipartFile invalid : List.of(blankName, traversal, slash, backslash)) {
            assertThatThrownBy(() -> validationService.validate(invalid))
                    .isInstanceOf(InvalidFileException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.INVALID_FILENAME);
        }
    }

    @Test
    void rejectsUnsupportedExtensionAndExtensionSignatureMismatch() {
        MockMultipartFile txt = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile mismatch = new MockMultipartFile(
                "file",
                "fake.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));

        assertThatThrownBy(() -> validationService.validate(txt))
                .isInstanceOf(UnsupportedFileTypeException.class);

        assertThatThrownBy(() -> validationService.validate(mismatch))
                .isInstanceOf(InvalidFileException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_FILE_SIGNATURE);
    }

    @Test
    void rejectsMimeTypeMismatch() {
        MockMultipartFile pdfWithWrongMime = new MockMultipartFile(
                "file", "tender.pdf", "text/plain", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));

        assertThatThrownBy(() -> validationService.validate(pdfWithWrongMime))
                .isInstanceOf(InvalidFileException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.MIME_TYPE_MISMATCH);
    }

    private byte[] createValidXlsxBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("xl/workbook.xml"));
            zip.write("<workbook/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }

    private byte[] createOle2HeaderBytes() {
        return new byte[]{
                (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1,
                0x01, 0x02, 0x03, 0x04
        };
    }
}
