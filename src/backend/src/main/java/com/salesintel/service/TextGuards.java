package com.salesintel.service;

import java.util.List;

final class TextGuards {
  private TextGuards() {}

  static String clean(String value) {
    return value == null ? "" : value.replaceAll("\\s+", " ").trim();
  }

  static boolean looksCorruptedLabel(String value) {
    String cleaned = clean(value);
    return cleaned.contains("???")
        || cleaned.indexOf('\uFFFD') >= 0
        || cleaned.indexOf('\u00e7') >= 0
        || cleaned.indexOf('\u00e5') >= 0
        || cleaned.indexOf('\u00e6') >= 0
        || cleaned.indexOf('\u00e4') >= 0
        || cleaned.indexOf('\u00e8') >= 0
        || cleaned.indexOf('\u00e9') >= 0;
  }

  static boolean hasCorruptedLabel(List<String> values) {
    return values != null && values.stream().anyMatch(TextGuards::looksCorruptedLabel);
  }
}
