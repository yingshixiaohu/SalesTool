package com.salesintel.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ExchangeRateService {
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private final HttpClient httpClient = HttpClient.newHttpClient();
  private final String usdCnyUrl;
  private final int timeoutSeconds;

  public ExchangeRateService(
      @Value("${sales-intel.exchange-rate.usd-cny-url:https://open.er-api.com/v6/latest/USD}") String usdCnyUrl,
      @Value("${sales-intel.exchange-rate.timeout-seconds:5}") int timeoutSeconds) {
    this.usdCnyUrl = usdCnyUrl;
    this.timeoutSeconds = timeoutSeconds;
  }

  public RateSnapshot currentUsdCny() {
    LocalDateTime fetchedAt = LocalDateTime.now();
    try {
      HttpRequest request =
          HttpRequest.newBuilder(URI.create(usdCnyUrl))
              .timeout(Duration.ofSeconds(Math.max(1, timeoutSeconds)))
              .GET()
              .build();
      HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() < 200 || response.statusCode() >= 300) {
        throw new IllegalStateException("exchange provider HTTP " + response.statusCode());
      }
      JsonNode body = MAPPER.readTree(response.body());
      BigDecimal rate = extractUsdCny(body);
      if (rate.compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalStateException("exchange provider returned invalid USD/CNY");
      }
      return new RateSnapshot(
          rate.setScale(4, RoundingMode.HALF_UP), "LIVE_PROVIDER:" + usdCnyUrl, fetchedAt);
    } catch (Exception exception) {
      return new RateSnapshot(new BigDecimal("7.2000"), "FIXED_VALIDATION_SNAPSHOT", fetchedAt);
    }
  }

  private static BigDecimal extractUsdCny(JsonNode body) {
    JsonNode direct = body.path("rates").path("CNY");
    if (direct.isNumber()) {
      return direct.decimalValue();
    }
    JsonNode conversionRate = body.path("conversion_rates").path("CNY");
    if (conversionRate.isNumber()) {
      return conversionRate.decimalValue();
    }
    JsonNode nested = body.path("usd").path("cny");
    if (nested.isNumber()) {
      return nested.decimalValue();
    }
    return BigDecimal.ZERO;
  }

  public record RateSnapshot(BigDecimal rate, String source, LocalDateTime fetchedAt) {}
}
