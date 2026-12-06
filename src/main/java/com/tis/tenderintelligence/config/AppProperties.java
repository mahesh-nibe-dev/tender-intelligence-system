package com.tis.tenderintelligence.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "tis.app")
public record AppProperties(
        @NotBlank(message = "Application name must not be blank")
        String name
) {
}
