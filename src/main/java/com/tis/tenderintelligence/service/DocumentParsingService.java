package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.dto.DocumentParsingResponse;
import com.tis.tenderintelligence.dto.DocumentUploadResponse.DocumentMetadata;
import com.tis.tenderintelligence.exception.DocumentParsingException;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.parser.DocumentParser;
import com.tis.tenderintelligence.parser.DocumentParserFactory;
import com.tis.tenderintelligence.validation.FileValidationService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentParsingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentParsingService.class);

    private final FileValidationService fileValidationService;
    private final DocumentParserFactory documentParserFactory;
    private final ParsingProperties parsingProperties;

    public DocumentParsingService(
            FileValidationService fileValidationService,
            DocumentParserFactory documentParserFactory,
            ParsingProperties parsingProperties) {
        this.fileValidationService = fileValidationService;
        this.documentParserFactory = documentParserFactory;
        this.parsingProperties = parsingProperties;
    }

    public DocumentParsingResponse parseDocument(MultipartFile file) {
        ParsedDocument parsed = parseToParsedDocument(file);
        return new DocumentParsingResponse(
                parsed.documentName(),
                parsed.documentFormat(),
                parsed.parsingStatus(),
                parsed.content(),
                parsed.warnings()
        );
    }

    /**
     * Validates and parses an uploaded tender document using isolated temporary storage,
     * preserving full page/sheet provenance for downstream normalization and extraction.
     */
    public ParsedDocument parseToParsedDocument(MultipartFile file) {
        DocumentMetadata metadata = fileValidationService.validate(file);
        DocumentParser parser = documentParserFactory.getParser(metadata.format());

        Path tempFile = null;
        try {
            tempFile = writeIsolatedTempFile(file, metadata.format().getExtension());
            ParsedDocument parsed = parser.parse(tempFile, metadata.originalFileName());

            log.info("Parsed document format={} status={} contentBlocks={} warnings={}",
                    parsed.documentFormat(),
                    parsed.parsingStatus(),
                    parsed.content().size(),
                    parsed.warnings().size());

            return parsed;
        } finally {
            deleteTempFileQuietly(tempFile);
        }
    }

    private Path writeIsolatedTempFile(MultipartFile file, String extension) {
        try {
            Path tempDir = resolveTempDirectory();
            Files.createDirectories(tempDir);
            Path tempFile = Files.createTempFile(tempDir, "tis-parse-", "." + extension);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return tempFile;
        } catch (IOException ex) {
            throw new DocumentParsingException("Failed to stage uploaded document for parsing", ex);
        }
    }

    private Path resolveTempDirectory() {
        String configured = parsingProperties.tempDir();
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured);
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "tis-parsing");
    }

    private void deleteTempFileQuietly(Path tempFile) {
        if (tempFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException ex) {
            log.warn("Failed to delete temporary parsing file");
        }
    }
}
