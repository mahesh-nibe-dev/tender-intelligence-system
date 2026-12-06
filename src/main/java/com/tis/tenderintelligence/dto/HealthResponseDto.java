package com.tis.tenderintelligence.dto;

import java.time.Instant;

public record HealthResponseDto(
        String status,
        String application,
        Instant timestamp
) {
}
