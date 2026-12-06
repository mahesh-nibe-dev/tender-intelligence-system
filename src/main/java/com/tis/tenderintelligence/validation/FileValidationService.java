package com.tis.tenderintelligence.validation;

import com.tis.tenderintelligence.config.UploadProperties;
import com.tis.tenderintelligence.dto.DocumentUploadResponse.DocumentMetadata;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.FileSizeExceededException;
import com.tis.tenderintelligence.exception.InvalidFileException;
import com.tis.tenderintelligence.exception.UnsupportedFileTypeException;
import com.tis.tenderintelligence.model.DocumentFormat;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileValidationService {

    private static final String GENERIC_OCTET_STREAM = "application/octet-stream";

    private static final Map<DocumentFormat, Set<String>> COMPATIBLE_MIME_TYPES = Map.of(
            DocumentFormat.PDF, Set.of("application/pdf", "application/x-pdf"),
            DocumentFormat.XLSX, Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            DocumentFormat.XLS, Set.of("application/vnd.ms-excel", "application/msexcel", "application/x-msexcel")
    );

    private final UploadProperties uploadProperties;
    private final FileTypeDetector fileTypeDetector;

    public FileValidationService(UploadProperties uploadProperties, FileTypeDetector fileTypeDetector) {
        this.uploadProperties = uploadProperties;
        this.fileTypeDetector = fileTypeDetector;
    }

    public DocumentMetadata validate(MultipartFile file) {
        if (file == null) {
            throw new InvalidFileException(ErrorCode.MISSING_FILE, "Required multipart parameter 'file' is missing");
        }
        if (file.isEmpty() || file.getSize() <= 0) {
            throw new InvalidFileException(ErrorCode.EMPTY_FILE, "Uploaded file must not be empty");
        }
        if (file.getSize() > uploadProperties.maxFileSizeBytes()) {
            throw new FileSizeExceededException(
                    "Uploaded file exceeds maximum allowed size of " + uploadProperties.maxFileSizeBytes() + " bytes");
        }

        String originalFilename = validateAndNormalizeFilename(file.getOriginalFilename());
        DocumentFormat expectedFormat = validateExtension(originalFilename);
        DocumentFormat detectedFormat = detectSignatureFormat(file);

        if (detectedFormat != expectedFormat) {
            throw new InvalidFileException(
                    ErrorCode.INVALID_FILE_SIGNATURE,
                    "File content signature does not match the declared ." + expectedFormat.getExtension() + " extension");
        }

        validateMimeType(file.getContentType(), expectedFormat);
        return new DocumentMetadata(originalFilename, detectedFormat, file.getSize());
    }

    private String validateAndNormalizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new InvalidFileException(ErrorCode.INVALID_FILENAME, "Uploaded filename must not be blank");
        }
        String trimmed = rawFilename.trim();
        if (trimmed.contains("..")
                || trimmed.contains("/")
                || trimmed.contains("\\")
                || trimmed.indexOf('\0') >= 0
                || hasControlCharacters(trimmed)) {
            throw new InvalidFileException(
                    ErrorCode.INVALID_FILENAME,
                    "Filename contains unsafe path traversal or control characters");
        }
        return trimmed;
    }

    private boolean hasControlCharacters(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private DocumentFormat validateExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex <= 0 || lastDotIndex == filename.length() - 1) {
            throw new UnsupportedFileTypeException("Uploaded file must include a supported extension");
        }
        String extension = filename.substring(lastDotIndex + 1).toLowerCase(Locale.ROOT);
        Set<String> allowed = uploadProperties.allowedExtensions().stream()
                .map(ext -> ext.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        if (!allowed.contains(extension)) {
            throw new UnsupportedFileTypeException("Unsupported file extension: ." + extension);
        }

        return DocumentFormat.fromExtension(extension)
                .orElseThrow(() -> new UnsupportedFileTypeException("Unsupported file extension: ." + extension));
    }

    private DocumentFormat detectSignatureFormat(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return fileTypeDetector.detectFormat(inputStream)
                    .orElseThrow(() -> new InvalidFileException(
                            ErrorCode.INVALID_FILE_SIGNATURE,
                            "File signature does not match a supported PDF, XLSX, or XLS container"));
        } catch (InvalidFileException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new InvalidFileException(
                    ErrorCode.INVALID_FILE_SIGNATURE,
                    "Uploaded file container could not be verified",
                    ex);
        }
    }

    private void validateMimeType(String rawContentType, DocumentFormat expectedFormat) {
        if (rawContentType == null || rawContentType.isBlank()) {
            return;
        }
        String normalizedMime = rawContentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        if (normalizedMime.isEmpty() || GENERIC_OCTET_STREAM.equals(normalizedMime)) {
            return;
        }
        Set<String> compatible = COMPATIBLE_MIME_TYPES.getOrDefault(expectedFormat, Set.of());
        if (!compatible.contains(normalizedMime)) {
            throw new InvalidFileException(
                    ErrorCode.MIME_TYPE_MISMATCH,
                    "Declared MIME type '" + normalizedMime + "' does not match ."
                            + expectedFormat.getExtension() + " format");
        }
    }
}
