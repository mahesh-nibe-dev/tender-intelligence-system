package com.tis.tenderintelligence.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "tis.upload")
public record UploadProperties(
        @Positive(message = "Maximum file size must be positive")
        long maxFileSizeBytes,

        @NotEmpty(message = "Allowed extensions must not be empty")
        List<String> allowedExtensions
) {
}
