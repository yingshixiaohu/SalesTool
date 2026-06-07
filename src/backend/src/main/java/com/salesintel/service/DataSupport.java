package com.salesintel.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.salesintel.model.Models.Evidence;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

final class DataSupport {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private DataSupport() {}

  static String id(String prefix) {
    return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  static List<String> split(String value) {
    if (value == null || value.isBlank()) {
      return List.of();
    }
    return Arrays.stream(value.split(",")).map(String::trim).filter(item -> !item.isBlank()).toList();
  }

  static String join(List<String> values) {
    if (values == null || values.isEmpty()) {
      return "";
    }
    return String.join(",", values);
  }

  static String valueOrDefault(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }

  static String evidenceJson(List<Evidence> evidence) {
    try {
      return MAPPER.writeValueAsString(evidence);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Failed to write evidence JSON", e);
    }
  }

  static List<Evidence> evidenceFromJson(String value) {
    if (value == null || value.isBlank()) {
      return List.of();
    }
    try {
      return MAPPER.readValue(value, new TypeReference<List<Evidence>>() {});
    } catch (JsonProcessingException e) {
      return List.of(new Evidence("原始证据", value));
    }
  }

  static BigDecimal money(BigDecimal value) {
    return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
  }

  static BigDecimal margin(BigDecimal cost, BigDecimal price) {
    if (cost == null || price == null || BigDecimal.ZERO.compareTo(price) == 0) {
      return null;
    }
    return price.subtract(cost).divide(price, 4, RoundingMode.HALF_UP);
  }
}
