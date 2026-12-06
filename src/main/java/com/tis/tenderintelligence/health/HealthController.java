package com.tis.tenderintelligence.health;

import com.tis.tenderintelligence.dto.HealthResponseDto;
import com.tis.tenderintelligence.service.HealthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<HealthResponseDto> checkHealth() {
        log.debug("Health check requested");
        return ResponseEntity.ok(healthService.getHealthStatus());
    }
}
