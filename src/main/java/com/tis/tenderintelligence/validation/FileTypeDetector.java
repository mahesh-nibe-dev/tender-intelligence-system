package com.tis.tenderintelligence.validation;

import com.tis.tenderintelligence.model.DocumentFormat;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.stereotype.Component;

@Component
public class FileTypeDetector {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] OLE2_MAGIC = new byte[]{
            (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
            (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1
    };
    private static final byte[] ZIP_LOCAL_HEADER_MAGIC = new byte[]{0x50, 0x4B, 0x03, 0x04};
    private static final int HEADER_PEEK_BYTES = 16;
    private static final int MAX_ZIP_ENTRIES_TO_INSPECT = 10_000;

    public Optional<DocumentFormat> detectFormat(InputStream inputStream) throws IOException {
        BufferedInputStream buffered = new BufferedInputStream(inputStream);
        buffered.mark(HEADER_PEEK_BYTES);
        byte[] header = buffered.readNBytes(HEADER_PEEK_BYTES);
        buffered.reset();

        if (startsWith(header, PDF_MAGIC)) {
            return Optional.of(DocumentFormat.PDF);
        }
        if (startsWith(header, OLE2_MAGIC)) {
            return Optional.of(DocumentFormat.XLS);
        }
        if (startsWith(header, ZIP_LOCAL_HEADER_MAGIC) && isOoxmlSpreadsheetContainer(buffered)) {
            return Optional.of(DocumentFormat.XLSX);
        }
        return Optional.empty();
    }

    private boolean isOoxmlSpreadsheetContainer(InputStream inputStream) throws IOException {
        boolean hasContentTypes = false;
        boolean hasWorkbookXml = false;
        int inspectedEntries = 0;

        try (ZipInputStream zip = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                inspectedEntries++;
                if (inspectedEntries > MAX_ZIP_ENTRIES_TO_INSPECT) {
                    return false;
                }
                String name = entry.getName();
                if ("[Content_Types].xml".equals(name)) {
                    hasContentTypes = true;
                } else if ("xl/workbook.xml".equals(name)) {
                    hasWorkbookXml = true;
                }
                if (hasContentTypes && hasWorkbookXml) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean startsWith(byte[] source, byte[] prefix) {
        if (source.length < prefix.length) {
            return false;
        }
        return Arrays.equals(source, 0, prefix.length, prefix, 0, prefix.length);
    }
}
