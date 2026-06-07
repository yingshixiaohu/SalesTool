package com.salesintel.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.salesintel.model.Models.AiSettings;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
public class AiProviderClient {
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private final HttpClient httpClient = HttpClient.newHttpClient();

  public ProviderResult complete(AiSettings settings, String skillCode, String prompt) {
    try {
      ObjectNode payload = MAPPER.createObjectNode();
      payload.put("model", settings.model());
      payload.put("max_tokens", settings.maxTokens());
      payload.put("temperature", settings.temperature());
      ArrayNode messages = payload.putArray("messages");
      ObjectNode system = messages.addObject();
      system.put("role", "system");
      system.put("content", "You are a sales workflow assistant. Keep output concise and require human review.");
      ObjectNode user = messages.addObject();
      user.put("role", "user");
      user.put("content", "Skill: " + skillCode + "\nInput: " + prompt);

      HttpRequest request =
          HttpRequest.newBuilder(completionsUri(settings.baseUrl()))
              .timeout(Duration.ofSeconds(Math.max(1, settings.timeoutSeconds())))
              .header("Authorization", "Bearer " + settings.apiKey())
              .header("Content-Type", "application/json")
              .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(payload)))
              .build();

      long started = System.nanoTime();
      HttpResponse<String> response =
          httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      int latencyMs = (int) Duration.ofNanos(System.nanoTime() - started).toMillis();
      if (response.statusCode() < 200 || response.statusCode() >= 300) {
        throw new IllegalStateException("AI provider HTTP " + response.statusCode());
      }
      JsonNode body = MAPPER.readTree(response.body());
      String content = body.path("choices").path(0).path("message").path("content").asText("");
      if (content.isBlank()) {
        throw new IllegalStateException("AI provider returned empty content");
      }
      int tokenUsage = body.path("usage").path("total_tokens").asInt(0);
      return new ProviderResult(content, tokenUsage, latencyMs);
    } catch (Exception exception) {
      throw new IllegalStateException("AI provider call failed: " + exception.getMessage(), exception);
    }
  }

  private static URI completionsUri(String baseUrl) {
    String normalized = baseUrl == null ? "" : baseUrl.strip();
    if (normalized.endsWith("/chat/completions")) {
      return URI.create(normalized);
    }
    if (normalized.endsWith("/")) {
      normalized = normalized.substring(0, normalized.length() - 1);
    }
    return URI.create(normalized + "/chat/completions");
  }

  public record ProviderResult(String content, int tokenUsage, int latencyMs) {}
}
