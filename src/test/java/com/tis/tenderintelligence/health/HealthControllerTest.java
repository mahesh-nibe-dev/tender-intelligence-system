package com.tis.tenderintelligence.health;

import com.tis.tenderintelligence.dto.HealthResponseDto;
import com.tis.tenderintelligence.service.HealthService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @Test
    void checkHealthReturnsOkWithExpectedJsonPayload() throws Exception {
        Instant fixedTime = Instant.parse("2026-12-06T04:00:00Z");
        when(healthService.getHealthStatus())
                .thenReturn(new HealthResponseDto("UP", "tender-intelligence-system", fixedTime));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("tender-intelligence-system"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-06T04:00:00Z"));

        verify(healthService).getHealthStatus();
    }
}
