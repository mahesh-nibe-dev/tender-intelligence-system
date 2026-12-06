package com.tis.tenderintelligence.dto;

import java.time.Instant;

public record ErrorResponseDto(
        Instant timestamp,
        int status,
        String errorCode,
        String message,
        String path
) {
}
