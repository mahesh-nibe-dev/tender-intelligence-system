package com.tis.tenderintelligence;

import com.tis.tenderintelligence.config.AppProperties;
import com.tis.tenderintelligence.controller.TenderAnalysisController;
import com.tis.tenderintelligence.exception.GlobalExceptionHandler;
import com.tis.tenderintelligence.health.HealthController;
import com.tis.tenderintelligence.service.BiddingConditionExtractionService;
import com.tis.tenderintelligence.service.HealthService;
import com.tis.tenderintelligence.service.PumpRequirementExtractionService;
import com.tis.tenderintelligence.service.StructuredJsonGenerationService;
import com.tis.tenderintelligence.service.TenderAnalysisService;
import com.tis.tenderintelligence.service.TextNormalizationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TenderIntelligenceApplicationTests {

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private HealthController healthController;

    @Autowired
    private HealthService healthService;

    @Autowired
    private GlobalExceptionHandler globalExceptionHandler;

    @Autowired
    private TextNormalizationService textNormalizationService;

    @Autowired
    private PumpRequirementExtractionService pumpRequirementExtractionService;

    @Autowired
    private BiddingConditionExtractionService biddingConditionExtractionService;

    @Autowired
    private StructuredJsonGenerationService structuredJsonGenerationService;

    @Autowired
    private TenderAnalysisService tenderAnalysisService;

    @Autowired
    private TenderAnalysisController tenderAnalysisController;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoadsWithCoreFoundationBeans() {
        assertThat(appProperties.name()).isEqualTo("tender-intelligence-system");
        assertThat(healthController).isNotNull();
        assertThat(healthService).isNotNull();
        assertThat(globalExceptionHandler).isNotNull();
        assertThat(textNormalizationService).isNotNull();
        assertThat(pumpRequirementExtractionService).isNotNull();
        assertThat(biddingConditionExtractionService).isNotNull();
        assertThat(structuredJsonGenerationService).isNotNull();
        assertThat(tenderAnalysisService).isNotNull();
        assertThat(tenderAnalysisController).isNotNull();
    }

    @Test
    void healthEndpointReturnsStructuredUpResponseEndToEnd() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("tender-intelligence-system"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }
}
