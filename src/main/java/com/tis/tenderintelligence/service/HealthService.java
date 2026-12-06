package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.config.AppProperties;
import com.tis.tenderintelligence.dto.HealthResponseDto;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

    private static final String STATUS_UP = "UP";

    private final AppProperties appProperties;

    public HealthService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public HealthResponseDto getHealthStatus() {
        return new HealthResponseDto(STATUS_UP, appProperties.name(), Instant.now());
    }
}
