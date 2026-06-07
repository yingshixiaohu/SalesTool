package com.salesintel.service;

import com.salesintel.model.Models.SourceSearchDiagnostics;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SourceSearchClient {
  private final String provider;

  public SourceSearchClient(@Value("${sales-intel.source-search.provider:disabled}") String provider) {
    this.provider = value(provider).isBlank() ? "disabled" : value(provider).toLowerCase(Locale.ROOT);
  }

  public SearchBatch search(List<String> queries, SearchContext context) {
    return new SearchBatch(
        provider,
        0,
        0,
        List.of(),
        "社区版仅保留搜索计划和接口边界，不自动扩展真实候选 URL。请在私有版或自定义连接器中接入合规搜索 API。",
        false);
  }

  public SourceSearchDiagnostics diagnostics() {
    return new SourceSearchDiagnostics(
        provider,
        "社区版搜索计划模式",
        false,
        false,
        "当前公开仓库不包含商业版源扩展策略。系统会保留源发现入口和搜索计划，但不会自动从互联网扩展真实候选 URL。",
        "如需生产获客，请接入你自己的合规搜索 API、公开目录连接器或使用私有商业版核心。");
  }

  private String value(String input) {
    return input == null ? "" : input.trim();
  }

  public record SearchContext(String country, String productProfileZh) {}

  public record SearchBatch(
      String provider,
      int expandedUrlCount,
      int filteredUrlCount,
      List<SearchResult> results,
      String message,
      boolean enabled) {}

  public record SearchResult(String title, String url, String snippet, String sourceType, String query) {}
}
