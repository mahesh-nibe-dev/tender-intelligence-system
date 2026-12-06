package com.tis.tenderintelligence.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "tis.ocr")
public record OcrProperties(
        boolean enabled,

        @NotBlank(message = "OCR executable path must not be blank")
        String executablePath,

        String tessdataPath,

        @NotBlank(message = "OCR language must not be blank")
        String language,

        @Positive(message = "OCR DPI must be positive")
        int dpi,

        @Positive(message = "Maximum rendered image width must be positive")
        int maxImageWidth,

        @Positive(message = "Maximum rendered image height must be positive")
        int maxImageHeight,

        @Positive(message = "OCR execution timeout must be positive")
        int timeoutSeconds
) {
}
