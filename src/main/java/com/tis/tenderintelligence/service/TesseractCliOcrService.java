package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.config.OcrProperties;
import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.exception.OcrProcessingException;
import com.tis.tenderintelligence.exception.OcrUnavailableException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TesseractCliOcrService implements OcrService {

    private static final Logger log = LoggerFactory.getLogger(TesseractCliOcrService.class);
    private static final int PROBE_TIMEOUT_SECONDS = 5;
    private static final int MAX_STDERR_BYTES = 8192;

    private final OcrProperties ocrProperties;
    private final ParsingProperties parsingProperties;

    public TesseractCliOcrService(OcrProperties ocrProperties, ParsingProperties parsingProperties) {
        this.ocrProperties = ocrProperties;
        this.parsingProperties = parsingProperties;
    }

    @Override
    public boolean isAvailable() {
        if (!ocrProperties.enabled()) {
            return false;
        }
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(ocrProperties.executablePath(), "--version");
            builder.redirectErrorStream(true);
            process = builder.start();
            drainStreamBounded(process.getInputStream(), MAX_STDERR_BYTES);
            boolean finished = process.waitFor(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (IOException ex) {
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    @Override
    public String recognizeText(BufferedImage image) {
        if (image == null) {
            throw new OcrProcessingException("Rendered page image must not be null");
        }
        validateImageBounds(image);
        if (!isAvailable()) {
            throw new OcrUnavailableException("Tesseract OCR engine is not available on this host");
        }

        Path tempImage = null;
        Process process = null;
        try {
            Path tempDir = resolveTempDirectory();
            Files.createDirectories(tempDir);
            tempImage = Files.createTempFile(tempDir, "tis-ocr-", ".png");
            if (!ImageIO.write(image, "png", tempImage.toFile())) {
                throw new OcrProcessingException("Failed to encode rendered PDF page as PNG");
            }

            List<String> command = buildTesseractCommand(tempImage);
            ProcessBuilder builder = new ProcessBuilder(command);
            process = builder.start();

            ByteArrayOutputStream stdoutBuffer = new ByteArrayOutputStream();
            ByteArrayOutputStream stderrBuffer = new ByteArrayOutputStream();
            Process finalProcess = process;
            Thread stdoutReader = Thread.ofVirtual().start(() -> copyQuietly(finalProcess.getInputStream(), stdoutBuffer));
            Thread stderrReader = Thread.ofVirtual().start(() -> copyBoundedQuietly(finalProcess.getErrorStream(), stderrBuffer, MAX_STDERR_BYTES));

            boolean completed = process.waitFor(ocrProperties.timeoutSeconds(), TimeUnit.SECONDS);
            if (!completed) {
                process.destroyForcibly();
                throw new OcrProcessingException(
                        "Tesseract OCR execution timed out after " + ocrProperties.timeoutSeconds() + " seconds");
            }

            stdoutReader.join(TimeUnit.SECONDS.toMillis(2));
            stderrReader.join(TimeUnit.SECONDS.toMillis(2));

            if (process.exitValue() != 0) {
                log.warn("Tesseract OCR exited with non-zero status={}", process.exitValue());
                throw new OcrProcessingException("Tesseract OCR failed with exit code " + process.exitValue());
            }

            return stdoutBuffer.toString(StandardCharsets.UTF_8);
        } catch (OcrUnavailableException | OcrProcessingException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OcrProcessingException("OCR execution was interrupted", ex);
        } catch (IOException ex) {
            throw new OcrProcessingException("Failed to execute OCR processing", ex);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            deleteTempFileQuietly(tempImage);
        }
    }

    private void validateImageBounds(BufferedImage image) {
        if (image.getWidth() > ocrProperties.maxImageWidth()
                || image.getHeight() > ocrProperties.maxImageHeight()) {
            throw new OcrProcessingException(
                    "Rendered page image exceeds maximum allowed OCR dimensions ("
                            + ocrProperties.maxImageWidth() + "x" + ocrProperties.maxImageHeight() + ")");
        }
    }

    private List<String> buildTesseractCommand(Path tempImage) {
        List<String> command = new ArrayList<>();
        command.add(ocrProperties.executablePath());
        command.add(tempImage.toAbsolutePath().toString());
        command.add("stdout");
        command.add("-l");
        command.add(ocrProperties.language());
        if (ocrProperties.tessdataPath() != null && !ocrProperties.tessdataPath().isBlank()) {
            command.add("--tessdata-dir");
            command.add(ocrProperties.tessdataPath().trim());
        }
        return command;
    }

    private Path resolveTempDirectory() {
        String configured = parsingProperties.tempDir();
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured);
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "tis-parsing");
    }

    private void deleteTempFileQuietly(Path tempImage) {
        if (tempImage == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempImage);
        } catch (IOException ex) {
            log.warn("Failed to delete temporary OCR image file");
        }
    }

    private void copyQuietly(InputStream inputStream, ByteArrayOutputStream output) {
        try {
            inputStream.transferTo(output);
        } catch (IOException ignored) {
        }
    }

    private void copyBoundedQuietly(InputStream inputStream, ByteArrayOutputStream output, int maxBytes) {
        try {
            byte[] buffer = new byte[1024];
            int total = 0;
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                int toWrite = Math.min(read, Math.max(0, maxBytes - total));
                if (toWrite > 0) {
                    output.write(buffer, 0, toWrite);
                    total += toWrite;
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void drainStreamBounded(InputStream inputStream, int maxBytes) {
        copyBoundedQuietly(inputStream, new ByteArrayOutputStream(), maxBytes);
    }
}
