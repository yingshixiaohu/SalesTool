package com.salesintel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MvcResult;

final class JsonTestSupport {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private JsonTestSupport() {}

  static String extract(MvcResult result, String fieldName) throws Exception {
    JsonNode root = MAPPER.readTree(result.getResponse().getContentAsString());
    JsonNode value = root.path("data").path(fieldName);
    if (value.isMissingNode() || value.isNull()) {
      throw new IllegalStateException("Missing data." + fieldName);
    }
    return value.asText();
  }

  static String extractFirstLeadId(MvcResult result) throws Exception {
    JsonNode root = MAPPER.readTree(result.getResponse().getContentAsString());
    JsonNode value = root.path("data").path("leads").path(0).path("id");
    if (value.isMissingNode() || value.isNull()) {
      throw new IllegalStateException("Missing data.leads[0].id");
    }
    return value.asText();
  }

  static String extractLeadIdByCompany(MvcResult result, String companyName) throws Exception {
    JsonNode root = MAPPER.readTree(result.getResponse().getContentAsString());
    for (JsonNode lead : root.path("data").path("leads")) {
      if (companyName.equals(lead.path("companyName").asText())) {
        return lead.path("id").asText();
      }
    }
    throw new IllegalStateException("Missing lead for company: " + companyName);
  }
}
