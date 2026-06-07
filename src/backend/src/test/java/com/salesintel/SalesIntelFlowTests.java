package com.salesintel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SalesIntelFlowTests {
  @Autowired private MockMvc mockMvc;

  @Test
  void healthEndpointIsAvailable() throws Exception {
    mockMvc.perform(get("/api/health")).andExpect(status().isOk());
  }

  @Test
  void communityEditionLoginAndSourceDiagnosticsWork() throws Exception {
    String token = login();

    MvcResult result =
        mockMvc
            .perform(get("/api/library/source-search-diagnostics").header("Authorization", token))
            .andExpect(status().isOk())
            .andReturn();

    assertThat(result.getResponse().getContentAsString()).contains("\"success\":true");
    assertThat(result.getResponse().getContentAsString()).contains("\"liveExpansionEnabled\":false");
  }

  @Test
  void communityEditionDiscoveryRunReturnsExplainableNoLeadResult() throws Exception {
    String token = login();

    MvcResult createResult =
        mockMvc
            .perform(
                post("/api/lead/discovery-runs")
                    .header("Authorization", token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {
                          "productDescription": "交换机/路由器",
                          "region": "肯尼亚",
                          "buyerRoles": ["系统集成商"],
                          "scenarios": ["园区网络升级"],
                          "excludedTerms": ["招聘"],
                          "searchDepth": 3
                        }
                        """))
            .andExpect(status().isOk())
            .andReturn();
    String runId = JsonTestSupport.extract(createResult, "runId");

    MvcResult runResult =
        mockMvc
            .perform(get("/api/lead/discovery-runs/" + runId).header("Authorization", token))
            .andExpect(status().isOk())
            .andReturn();

    String body = runResult.getResponse().getContentAsString();
    assertThat(body).contains("REAL_EVIDENCE_REQUIRED");
    assertThat(body).contains("COMMUNITY_CORE_NOT_INCLUDED");
  }

  private String login() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"sales@example.com\",\"password\":\"password\"}"))
            .andExpect(status().isOk())
            .andReturn();
    return JsonTestSupport.extract(result, "token");
  }
}
