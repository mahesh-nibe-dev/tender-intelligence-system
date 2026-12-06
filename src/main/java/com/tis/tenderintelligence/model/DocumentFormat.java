package com.tis.tenderintelligence.model;

import java.util.Arrays;
import java.util.Optional;

public enum DocumentFormat {
    PDF("pdf", "application/pdf"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    XLS("xls", "application/vnd.ms-excel");

    private final String extension;
    private final String primaryMimeType;

    DocumentFormat(String extension, String primaryMimeType) {
        this.extension = extension;
        this.primaryMimeType = primaryMimeType;
    }

    public String getExtension() {
        return extension;
    }

    public String getPrimaryMimeType() {
        return primaryMimeType;
    }

    public static Optional<DocumentFormat> fromExtension(String extension) {
        if (extension == null || extension.isBlank()) {
            return Optional.empty();
        }
        String normalized = extension.trim().toLowerCase();
        return Arrays.stream(values())
                .filter(format -> format.extension.equals(normalized))
                .findFirst();
    }
}
