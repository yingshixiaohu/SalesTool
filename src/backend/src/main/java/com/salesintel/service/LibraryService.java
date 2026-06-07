package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.join;
import static com.salesintel.service.DataSupport.split;
import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.CatalogImportChange;
import com.salesintel.model.Models.CatalogImportResult;
import com.salesintel.model.Models.Product;
import com.salesintel.model.Models.LeadEvidencePage;
import com.salesintel.model.Models.SourceFetchJob;
import com.salesintel.model.Models.SourceHealthSummary;
import com.salesintel.model.Models.SourceItem;
import com.salesintel.model.Models.SourceLibrary;
import com.salesintel.model.Models.SourceRefreshResult;
import com.salesintel.model.Models.SourceUpsertRequest;
import com.salesintel.model.Models.SourceValidationResult;
import com.salesintel.model.Models.User;
import com.salesintel.service.PublicSourceFetcher.FetchedPage;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LibraryService {
  private final JdbcTemplate jdbc;
  private final AuthService authService;
  private final SourceFetchWorker sourceFetchWorker;
  private final ContactVerificationService contactVerificationService;
  private final PublicSourceFetcher publicSourceFetcher;
  private static final String PLACEHOLDER_SOURCE_MODE = "PLACEHOLDER_SOURCE";
  private static final String LIVE_PUBLIC_SOURCE_MODE = "LIVE_PUBLIC_SOURCE";
  private static final String UNVERIFIED_SOURCE_MODE = "UNVERIFIED_SOURCE";

  public LibraryService(
      JdbcTemplate jdbc,
      AuthService authService,
      SourceFetchWorker sourceFetchWorker,
      ContactVerificationService contactVerificationService,
      PublicSourceFetcher publicSourceFetcher) {
    this.jdbc = jdbc;
    this.authService = authService;
    this.sourceFetchWorker = sourceFetchWorker;
    this.contactVerificationService = contactVerificationService;
    this.publicSourceFetcher = publicSourceFetcher;
  }

  public List<Product> products(User user) {
    return jdbc.query(
        """
        SELECT id, sku, name, brand, category, cost_usd, currency, updated_at
        FROM product_catalog
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY updated_at DESC, sku ASC
        """,
        (rs, rowNum) -> mapProduct(rs),
        user.tenantId(),
        user.id());
  }

  public CatalogImportResult importProducts(User user, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("Catalog file is required");
    }
    List<ProductRow> rows = readProductRows(file);
    int imported = 0;
    int created = 0;
    int updatedCount = 0;
    int unchanged = 0;
    int conflicts = 0;
    List<CatalogImportChange> changes = new ArrayList<>();
    for (ProductRow row : rows) {
      if (row.sku().isBlank()) {
        continue;
      }
      Product existing =
          jdbc.query(
                  """
                  SELECT id, sku, name, brand, category, cost_usd, currency, updated_at
                  FROM product_catalog
                  WHERE tenant_id = ? AND owner_user_id = ? AND sku = ?
                  """,
                  (rs, rowNum) -> mapProduct(rs),
                  user.tenantId(),
                  user.id(),
                  row.sku())
              .stream()
              .findFirst()
              .orElse(null);
      if (existing != null
          && existing.costUsd().compareTo(row.costUsd()) == 0
          && existing.currency().equalsIgnoreCase(row.currency())
          && existing.name().equals(row.name())
          && existing.brand().equals(row.brand())
          && existing.category().equals(row.category())) {
        unchanged++;
        changes.add(new CatalogImportChange(row.sku(), "unchanged", existing.costUsd().toPlainString(), row.costUsd().toPlainString(), existing.currency(), row.currency(), "未变化"));
        imported++;
        continue;
      }
      int updated =
          jdbc.update(
              """
              UPDATE product_catalog
              SET name = ?, brand = ?, category = ?, cost_usd = ?, currency = ?, updated_at = CURRENT_TIMESTAMP
              WHERE tenant_id = ? AND owner_user_id = ? AND sku = ?
              """,
              row.name(),
              row.brand(),
              row.category(),
              row.costUsd(),
              row.currency(),
              user.tenantId(),
              user.id(),
              row.sku());
      if (updated == 0) {
        jdbc.update(
            """
            INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            id("prod"),
            user.tenantId(),
            user.id(),
            row.sku(),
            row.name(),
            row.brand(),
            row.category(),
            row.costUsd(),
            row.currency());
        created++;
        changes.add(new CatalogImportChange(row.sku(), "created", "", row.costUsd().toPlainString(), "", row.currency(), "新增产品"));
      } else {
        updatedCount++;
        String note = existing != null && existing.costUsd().compareTo(row.costUsd()) != 0 ? "成本价变化，需要报价前复核" : "产品信息更新";
        if (existing != null && existing.costUsd().compareTo(row.costUsd()) != 0) {
          conflicts++;
        }
        changes.add(
            new CatalogImportChange(
                row.sku(),
                "updated",
                existing == null ? "" : existing.costUsd().toPlainString(),
                row.costUsd().toPlainString(),
                existing == null ? "" : existing.currency(),
                row.currency(),
                note));
      }
      imported++;
    }
    String versionId = id("catver");
    jdbc.update(
        """
        INSERT INTO catalog_versions (id, tenant_id, owner_user_id, file_name, imported)
        VALUES (?, ?, ?, ?, ?)
        """,
        versionId,
        user.tenantId(),
        user.id(),
        file.getOriginalFilename() == null ? "catalog" : file.getOriginalFilename(),
        imported);
    authService.audit(user, "product_import", file.getOriginalFilename(), "Imported " + imported + " product rows");
    return new CatalogImportResult(versionId, imported, created, updatedCount, unchanged, conflicts, changes.stream().limit(50).toList());
  }

  public SourceLibrary sourceLibrary(User user) {
    cleanupCorruptedSources(user.tenantId());
    List<SourceItem> sources =
        jdbc.query(
            """
            %s
            FROM source_registry
            WHERE tenant_id = ?
            ORDER BY is_candidate ASC, quality_score DESC
            """
                .formatted(sourceSelectSql()),
            (rs, rowNum) -> mapSource(rs),
            user.tenantId());
    return new SourceLibrary(
        sources.stream().filter(item -> !item.candidate()).toList(),
        sources.stream().filter(SourceItem::candidate).toList());
  }

  public SourceItem createSource(User user, SourceUpsertRequest request) {
    SourceUpsert normalized = normalizeSourceRequest(request);
    String sourceId = id("src");
    jdbc.update(
        """
        INSERT INTO source_registry (id, tenant_id, name, source_type, url, countries, product_tags,
                                     buyer_roles, scenarios, status, health_status, refresh_policy,
                                     refresh_timezone, refresh_cycle, last_refreshed_at, next_refresh_at,
                                     quality_score, is_candidate)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'formal', 'testing',
                'weekly_saturday_early_morning', ?, ?, NULL, ?, ?, FALSE)
        """,
        sourceId,
        user.tenantId(),
        normalized.name(),
        normalized.sourceType(),
        normalized.url(),
        join(normalized.countries()),
        join(normalized.productTags()),
        join(normalized.buyerRoles()),
        join(normalized.scenarios()),
        normalized.refreshTimezone(),
        normalized.refreshCycle(),
        nextRefreshAt(normalized.refreshCycle()),
        normalized.qualityScore());
    authService.audit(user, "source_create", sourceId, "Created source " + normalized.name());
    return sourceById(user, sourceId);
  }

  public SourceItem updateSource(User user, String sourceId, SourceUpsertRequest request) {
    ensureSourceVisible(user, sourceId);
    SourceUpsert normalized = normalizeSourceRequest(request);
    int updated =
        jdbc.update(
            """
            UPDATE source_registry
            SET name = ?, source_type = ?, url = ?, countries = ?, product_tags = ?,
                buyer_roles = ?, scenarios = ?, status = 'formal', health_status = 'testing',
                refresh_policy = 'weekly_saturday_early_morning', refresh_timezone = ?,
                refresh_cycle = ?, next_refresh_at = ?, quality_score = ?, is_candidate = FALSE
            WHERE tenant_id = ? AND id = ?
            """,
            normalized.name(),
            normalized.sourceType(),
            normalized.url(),
            join(normalized.countries()),
            join(normalized.productTags()),
            join(normalized.buyerRoles()),
            join(normalized.scenarios()),
            normalized.refreshTimezone(),
            normalized.refreshCycle(),
            nextRefreshAt(normalized.refreshCycle()),
            normalized.qualityScore(),
            user.tenantId(),
            sourceId);
    if (updated == 0) {
      throw new IllegalArgumentException("Source not found");
    }
    authService.audit(user, "source_update", sourceId, "Updated source " + normalized.name());
    return sourceById(user, sourceId);
  }

  public SourceItem disableSource(User user, String sourceId) {
    ensureSourceVisible(user, sourceId);
    jdbc.update(
        """
        UPDATE source_registry
        SET status = 'disabled',
            health_status = 'disabled',
            last_fetch_status = CASE WHEN last_fetch_status = 'never' THEN 'disabled' ELSE last_fetch_status END,
            last_fetch_error = 'Source disabled by user',
            next_refresh_at = NULL,
            is_candidate = FALSE
        WHERE tenant_id = ? AND id = ?
        """,
        user.tenantId(),
        sourceId);
    authService.audit(user, "source_disable", sourceId, "Disabled source");
    return sourceById(user, sourceId);
  }

  public SourceRefreshResult refreshSource(User user, String sourceId) {
    SourceRefreshResult result = sourceFetchWorker.refresh(user, sourceId, "manual");
    authService.audit(user, "source_refresh", sourceId, "Manual source refresh");
    return result;
  }

  public SourceValidationResult validateSource(User user, String sourceId) {
    SourceItem source = sourceById(user, sourceId);
    SourceValidationResult result = validateSourceShape(source);
    jdbc.update(
        """
        INSERT INTO source_validation_jobs
          (id, tenant_id, source_id, status, score, page_type, failure_category, message, recommendation, evidence_count)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        id("srcval"),
        user.tenantId(),
        sourceId,
        result.status(),
        result.score(),
        result.pageType(),
        result.failureCategory(),
        result.message(),
        result.recommendation(),
        result.evidenceCount());
    jdbc.update(
        """
        UPDATE source_registry
        SET validation_status = ?, validation_score = ?, validation_failure_category = ?,
            validation_page_type = ?, validation_message = ?, validation_recommendation = ?,
            validation_evidence_count = ?, validated_at = CURRENT_TIMESTAMP,
            health_status = CASE WHEN ? = 'passed' AND health_status <> 'disabled' THEN 'testing' ELSE health_status END,
            quality_score = GREATEST(quality_score, ?)
        WHERE tenant_id = ? AND id = ?
        """,
        result.status(),
        result.score(),
        result.failureCategory(),
        result.pageType(),
        result.message(),
        result.recommendation(),
        result.evidenceCount(),
        result.status(),
        result.score(),
        user.tenantId(),
        sourceId);
    authService.audit(user, "source_validate", sourceId, "Validated source: " + result.status());
    return new SourceValidationResult(
        sourceId,
        result.status(),
        result.score(),
        result.pageType(),
        result.failureCategory(),
        result.message(),
        result.recommendation(),
        result.evidenceCount(),
        result.promotable(),
        LocalDateTime.now());
  }

  public SourceItem promoteCandidate(User user, String sourceId) {
    SourceItem source = sourceById(user, sourceId);
    if (!source.candidate()) {
      throw new IllegalArgumentException("Candidate source not found");
    }
    if (!sourcePromotable(source)) {
      throw new IllegalStateException(
          "候选源尚未通过验证，不能晋升正式源；请先执行源验证，并确保不是搜索结果页/登录页且至少解析到 1 条公司或项目证据。");
    }
    int updated =
        jdbc.update(
            """
            UPDATE source_registry
            SET is_candidate = FALSE, status = 'formal', health_status = 'healthy',
                reviewed_by_user_id = ?, reviewed_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND id = ? AND is_candidate = TRUE
            """,
            user.id(),
            user.tenantId(),
            sourceId);
    if (updated == 0) {
      throw new IllegalArgumentException("Candidate source not found");
    }
    authService.audit(user, "source_promote", sourceId, "Promoted candidate source");
    return jdbc.queryForObject(
        """
        %s
        FROM source_registry
        WHERE tenant_id = ? AND id = ?
        """
            .formatted(sourceSelectSql()),
        (rs, rowNum) -> mapSource(rs),
        user.tenantId(),
        sourceId);
  }

  private SourceValidationResult validateSourceShape(SourceItem source) {
    LocalDateTime now = LocalDateTime.now();
    if (isSearchResultPageUrl(source.url()) || source.sourceType().startsWith("search_plan")) {
      return new SourceValidationResult(
          source.id(),
          "failed",
          5,
          "SEARCH_RESULT_PAGE",
          "SEARCH_RESULT_PAGE",
          "该 URL 是搜索结果页或搜索计划，不是稳定公开数据源。",
          "请从搜索结果中选择具体的行业目录、协会会员、展会名录、采购公告或公司目录 URL 后再验证。",
          0,
          false,
          now);
    }
    if (isPlaceholderUrl(source.url())) {
      return new SourceValidationResult(
          source.id(),
          "failed",
          10,
          "PLACEHOLDER",
          "PLACEHOLDER_SOURCE",
          "该 URL 是占位源或 example.com，不能产出真实客户证据。",
          "替换为公开可访问的真实目录页或项目公告页。",
          0,
          false,
          now);
    }

    List<FetchedPage> evidencePages = publicSourceFetcher.fetchEvidencePages(source.url(), 5);
    if (evidencePages.isEmpty()) {
      String failureCategory =
          publicSourceFetcher.fetch(source.url())
              .map(page -> landingFailureCategory(source, page))
              .orElse("NETWORK_OR_TIMEOUT");
      return new SourceValidationResult(
          source.id(),
          "failed",
          "NETWORK_OR_TIMEOUT".equals(failureCategory) ? 20 : 35,
          "LANDING_OR_UNPARSED_PAGE",
          failureCategory,
          "源页面可访问性或解析结构不足，未解析到公司级/项目级证据。",
          validationRecommendation(failureCategory),
          0,
          false,
          now);
    }

    long contactPages =
        evidencePages.stream().filter(page -> !"public_page_visible_text".equals(page.contactSource())).count();
    int score = 55 + Math.min(25, evidencePages.size() * 12) + (contactPages > 0 ? 18 : 0);
    if (source.countries().stream().anyMatch(country -> !"Global".equalsIgnoreCase(country))) {
      score += 4;
    }
    if (!source.productTags().isEmpty() && source.productTags().stream().noneMatch(String::isBlank)) {
      score += 4;
    }
    score = Math.min(100, score);
    boolean promotable = score >= 70;
    return new SourceValidationResult(
        source.id(),
        promotable ? "passed" : "failed",
        score,
        "COMPANY_OR_PROJECT_EVIDENCE",
        promotable ? "" : "LOW_EVIDENCE_SCORE",
        "已解析到 " + evidencePages.size() + " 条公开证据，其中 " + contactPages + " 条包含可见联系方式。",
        promotable ? "可以晋升为正式源，晋升后进入周期刷新。" : "证据数量或联系方式不足，建议补解析规则或更换更具体的目录页。",
        evidencePages.size(),
        promotable,
        now);
  }

  private boolean sourcePromotable(SourceItem source) {
    return source.candidate()
        && "passed".equals(source.validationStatus())
        && source.validationScore() >= 70
        && source.validationEvidenceCount() >= 1
        && !source.validationFailureCategory().equals("SEARCH_RESULT_PAGE")
        && !source.validationFailureCategory().equals("PLACEHOLDER_SOURCE")
        && !source.validationPageType().equals("SEARCH_RESULT_PAGE");
  }

  private String landingFailureCategory(SourceItem source, FetchedPage page) {
    String text =
        (source.url() + " " + source.sourceType() + " " + page.title() + " " + page.excerpt())
            .toLowerCase(Locale.ROOT);
    if (isSearchResultPageUrl(source.url()) || text.contains("search result")) {
      return "SEARCH_RESULT_PAGE";
    }
    if (text.contains("login") || text.contains("sign in") || text.contains("captcha") || text.contains("cloudflare")) {
      return "LOGIN_OR_BOT_PROTECTION";
    }
    if (text.contains("directory")
        || text.contains("locator")
        || text.contains("members")
        || text.contains("exhibitor")
        || text.contains("catalog")) {
      return "NO_COMPANY_EVIDENCE";
    }
    return "NO_COMPANY_EVIDENCE";
  }

  private String validationRecommendation(String failureCategory) {
    return switch (failureCategory) {
      case "SEARCH_RESULT_PAGE" -> "不要保存搜索页本身，请保存搜索结果中的具体公开目录/公告 URL。";
      case "LOGIN_OR_BOT_PROTECTION" -> "该页面需要登录、验证码或风控拦截，不适合作为公开源；请更换开放目录或使用官方 API。";
      case "NO_COMPANY_EVIDENCE" -> "当前页面像目录入口但未解析出具体公司/项目，请配置解析规则或换成公司列表/详情页。";
      case "NETWORK_OR_TIMEOUT" -> "网络不可达或超时，请检查 URL 是否公开可访问，避免依赖私有平台或反爬页面。";
      default -> "请检查源 URL、页面结构和解析规则。";
    };
  }

  public List<SourceFetchJob> sourceFetchJobs(User user, String sourceId) {
    ensureSourceVisible(user, sourceId);
    return jdbc.query(
        """
        SELECT id, source_id, status, trigger_type, error_message, failure_category, retry_count, created_at
        FROM source_fetch_jobs
        WHERE tenant_id = ? AND source_id = ?
        ORDER BY created_at DESC
        LIMIT 20
        """,
        (rs, rowNum) ->
            new SourceFetchJob(
                rs.getString("id"),
                rs.getString("source_id"),
                rs.getString("status"),
                rs.getString("trigger_type"),
                rs.getString("error_message"),
                derivedFailureCategory(sourceId, rs.getString("failure_category"), rs.getString("error_message")),
                rs.getInt("retry_count"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        user.tenantId(),
        sourceId);
  }

  public List<LeadEvidencePage> sourceEvidencePages(User user, String sourceId) {
    ensureSourceVisible(user, sourceId);
    return jdbc.query(
        """
        SELECT id, lead_id, source_id, url, page_title, excerpt, contact_source, data_mode, fetched_at
        FROM lead_evidence_pages
        WHERE tenant_id = ? AND source_id = ?
        ORDER BY fetched_at DESC
        LIMIT 50
        """,
        (rs, rowNum) ->
            new LeadEvidencePage(
                rs.getString("id"),
                rs.getString("lead_id"),
                rs.getString("source_id"),
                rs.getString("url"),
                rs.getString("page_title"),
                rs.getString("excerpt"),
                rs.getString("contact_source"),
                rs.getString("data_mode"),
                contactVerificationService.verificationForEvidence(
                    user.tenantId(),
                    rs.getString("source_id"),
                    rs.getString("id"),
                    rs.getString("contact_source")),
                rs.getTimestamp("fetched_at").toLocalDateTime()),
        user.tenantId(),
        sourceId);
  }

  public SourceHealthSummary sourceHealth(User user, String sourceId) {
    SourceItem source =
        jdbc.query(
                """
                %s
                FROM source_registry
                WHERE tenant_id = ? AND id = ?
                """
                    .formatted(sourceSelectSql()),
                (rs, rowNum) -> mapSource(rs),
                user.tenantId(),
                sourceId)
            .stream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Source not found"));
    Integer evidencePages =
        jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM lead_evidence_pages
            WHERE tenant_id = ? AND source_id = ? AND data_mode = 'PUBLIC_PAGE_EVIDENCE'
            """,
            Integer.class,
            user.tenantId(),
            sourceId);
    Integer failedJobs =
        jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM source_fetch_jobs
            WHERE tenant_id = ? AND source_id = ? AND status = 'failed'
            """,
            Integer.class,
            user.tenantId(),
            sourceId);
    Integer rateLimitedJobs =
        jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM source_fetch_jobs
            WHERE tenant_id = ? AND source_id = ? AND status = 'rate_limited'
            """,
            Integer.class,
            user.tenantId(),
            sourceId);
    int evidenceCount = evidencePages == null ? 0 : evidencePages;
    String failureCategory = latestFailureCategory(user, source);
    return new SourceHealthSummary(
        source.id(),
        source.dataMode(),
        source.healthStatus(),
        source.lastFetchStatus(),
        source.lastFetchError(),
        failureCategory,
        evidenceCount,
        failedJobs == null ? 0 : failedJobs,
        rateLimitedJobs == null ? 0 : rateLimitedJobs,
        source.nextRefreshAt(),
        sourceRecommendation(source, evidenceCount, failureCategory));
  }

  private String latestFailureCategory(User user, SourceItem source) {
    return jdbc.query(
            """
            SELECT failure_category, error_message
            FROM source_fetch_jobs
            WHERE tenant_id = ? AND source_id = ?
            ORDER BY created_at DESC
            LIMIT 1
            """,
            (rs, rowNum) ->
                derivedFailureCategory(source.id(), rs.getString("failure_category"), rs.getString("error_message")),
            user.tenantId(),
            source.id())
        .stream()
        .findFirst()
        .orElse("");
  }

  private String derivedFailureCategory(String sourceId, String storedCategory, String errorMessage) {
    if (storedCategory != null && !storedCategory.isBlank()) {
      return storedCategory;
    }
    SourceItem source =
        jdbc.query(
                """
                %s
                FROM source_registry
                WHERE id = ?
                """.formatted(sourceSelectSql()),
                (rs, rowNum) -> mapSource(rs),
                sourceId)
            .stream()
            .findFirst()
            .orElse(null);
    if (source == null) {
      return "";
    }
    return inferFailureCategory(source.url(), source.sourceType(), errorMessage);
  }

  private String inferFailureCategory(String url, String sourceType, String errorMessage) {
    String normalized = (valueOrDefault(url, "") + " " + valueOrDefault(sourceType, "") + " " + valueOrDefault(errorMessage, ""))
        .toLowerCase(Locale.ROOT);
    if (isPlaceholderUrl(url)) {
      return "PLACEHOLDER_SOURCE";
    }
    if (normalized.contains("google.com/search")
        || normalized.contains("bing.com/search")
        || normalized.contains("duckduckgo.com")
        || normalized.contains("yandex.com/search")
        || normalized.contains("search?q=")) {
      return "SEARCH_RESULT_PAGE";
    }
    if (normalized.contains("rate") || normalized.contains("limit") || normalized.contains("限流")) {
      return "RATE_LIMITED";
    }
    if (normalized.contains("directory")
        || normalized.contains("locator")
        || normalized.contains("exhibitor")
        || normalized.contains("partner")
        || normalized.contains("association")
        || normalized.contains("catalog")) {
      return "NO_COMPANY_EVIDENCE";
    }
    return "NETWORK_OR_TIMEOUT";
  }

  SourceItem mapSource(ResultSet rs) throws SQLException {
    String sourceType = rs.getString("source_type");
    List<String> countries = split(rs.getString("countries"));
    List<String> productTags = split(rs.getString("product_tags"));
    List<String> buyerRoles = split(rs.getString("buyer_roles"));
    List<String> scenarios = split(rs.getString("scenarios"));
    String dataMode =
        sourceDataMode(rs.getString("url"), rs.getString("last_fetch_status"), rs.getInt("last_fetch_evidence_count"));
    String dataModeNote =
        sourceDataModeNote(rs.getString("url"), rs.getString("last_fetch_status"), rs.getInt("last_fetch_evidence_count"));
    return new SourceItem(
        rs.getString("id"),
        rs.getString("name"),
        sourceType,
        rs.getString("url"),
        countries,
        productTags,
        buyerRoles,
        scenarios,
        rs.getString("status"),
        rs.getString("health_status"),
        rs.getString("refresh_policy"),
        rs.getString("refresh_timezone"),
        rs.getString("refresh_cycle"),
        rs.getTimestamp("last_refreshed_at") == null
            ? null
            : rs.getTimestamp("last_refreshed_at").toLocalDateTime(),
        rs.getTimestamp("next_refresh_at") == null
            ? null
            : rs.getTimestamp("next_refresh_at").toLocalDateTime(),
        rs.getString("last_fetch_status"),
        rs.getString("last_fetch_error"),
        rs.getString("last_fetch_job_id"),
        rs.getInt("last_fetch_evidence_count"),
        rs.getString("country_focus"),
        rs.getString("product_category"),
        rs.getString("buyer_role_focus"),
        rs.getString("project_scenario"),
        rs.getString("discovery_query"),
        rs.getInt("discovery_confidence"),
        rs.getString("discovery_reason"),
        rs.getTimestamp("discovered_at") == null
            ? null
            : rs.getTimestamp("discovered_at").toLocalDateTime(),
        rs.getString("reviewed_by_user_id"),
        rs.getTimestamp("reviewed_at") == null ? null : rs.getTimestamp("reviewed_at").toLocalDateTime(),
        rs.getString("validation_status"),
        rs.getInt("validation_score"),
        rs.getString("validation_failure_category"),
        rs.getString("validation_page_type"),
        rs.getString("validation_message"),
        rs.getString("validation_recommendation"),
        rs.getInt("validation_evidence_count"),
        rs.getTimestamp("validated_at") == null ? null : rs.getTimestamp("validated_at").toLocalDateTime(),
        rs.getInt("quality_score"),
        rs.getBoolean("is_candidate"),
        dataMode,
        dataModeNote,
        channelLabelZh(sourceType),
        targetCustomerLabelsZh(buyerRoles),
        industryLabelsZh(productTags),
        sourceDescriptionZh(sourceType, countries, buyerRoles, productTags, scenarios, dataMode, dataModeNote));
  }

  private String sourceSelectSql() {
    return """
        SELECT id, name, source_type, url, countries, product_tags, buyer_roles, scenarios,
               status, health_status, refresh_policy, refresh_timezone, refresh_cycle,
               last_refreshed_at, next_refresh_at, last_fetch_status, last_fetch_error,
               last_fetch_job_id, last_fetch_evidence_count,
               country_focus, product_category, buyer_role_focus, project_scenario,
               discovery_query, discovery_confidence, discovery_reason, discovered_at,
               reviewed_by_user_id, reviewed_at,
               validation_status, validation_score, validation_failure_category, validation_page_type,
               validation_message, validation_recommendation, validation_evidence_count, validated_at,
               quality_score, is_candidate
        """;
  }

  private void ensureSourceVisible(User user, String sourceId) {
    Integer count =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM source_registry WHERE tenant_id = ? AND id = ?",
            Integer.class,
            user.tenantId(),
            sourceId);
    if (count == null || count == 0) {
      throw new IllegalArgumentException("Source not found");
    }
  }

  private SourceItem sourceById(User user, String sourceId) {
    return jdbc.query(
            """
            %s
            FROM source_registry
            WHERE tenant_id = ? AND id = ?
            """
                .formatted(sourceSelectSql()),
            (rs, rowNum) -> mapSource(rs),
            user.tenantId(),
            sourceId)
        .stream()
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Source not found"));
  }

  private SourceUpsert normalizeSourceRequest(SourceUpsertRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Source request is required");
    }
    String name = valueOrDefault(request.name(), "").trim();
    String url = valueOrDefault(request.url(), "").trim();
    if (name.isBlank()) {
      throw new IllegalArgumentException("Source name is required");
    }
    if (url.isBlank()) {
      throw new IllegalArgumentException("Source URL is required");
    }
    if (TextGuards.looksCorruptedLabel(name)
        || TextGuards.hasCorruptedLabel(request.countries())
        || TextGuards.hasCorruptedLabel(request.productTags())
        || TextGuards.hasCorruptedLabel(request.buyerRoles())
        || TextGuards.hasCorruptedLabel(request.scenarios())) {
      throw new IllegalArgumentException("公开源信息疑似编码异常，请使用中文或英文重新输入");
    }
    return new SourceUpsert(
        name,
        valueOrDefault(request.sourceType(), "company_directory").trim(),
        url,
        normalizeList(request.countries(), "Global"),
        normalizeList(request.productTags(), "export product"),
        normalizeList(request.buyerRoles(), "buyer"),
        normalizeList(request.scenarios(), "procurement"),
        valueOrDefault(request.refreshCycle(), "weekly").trim(),
        valueOrDefault(request.refreshTimezone(), "UTC").trim(),
        clampQualityScore(request.qualityScore()));
  }

  private List<String> normalizeList(List<String> values, String fallback) {
    if (values == null || values.isEmpty()) {
      return List.of(fallback);
    }
    List<String> cleaned =
        values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .distinct()
            .limit(20)
            .toList();
    return cleaned.isEmpty() ? List.of(fallback) : cleaned;
  }

  private void cleanupCorruptedSources(String tenantId) {
    jdbc.update(
        """
        DELETE FROM source_registry
        WHERE tenant_id = ?
          AND (
            name LIKE '%???%'
            OR countries LIKE '%???%'
            OR product_tags LIKE '%???%'
            OR buyer_roles LIKE '%???%'
            OR scenarios LIKE '%???%'
            OR country_focus LIKE '%???%'
            OR product_category LIKE '%???%'
            OR buyer_role_focus LIKE '%???%'
            OR project_scenario LIKE '%???%'
            OR name LIKE '%�%'
            OR countries LIKE '%�%'
            OR product_tags LIKE '%�%'
            OR buyer_roles LIKE '%�%'
            OR scenarios LIKE '%�%'
            OR country_focus LIKE '%�%'
            OR product_category LIKE '%�%'
            OR buyer_role_focus LIKE '%�%'
            OR project_scenario LIKE '%�%'
          )
        """,
        tenantId);
  }

  private int clampQualityScore(Integer qualityScore) {
    if (qualityScore == null) {
      return 70;
    }
    return Math.max(1, Math.min(100, qualityScore));
  }

  private LocalDateTime nextRefreshAt(String refreshCycle) {
    String normalized = valueOrDefault(refreshCycle, "weekly").toLowerCase(Locale.ROOT);
    int days =
        switch (normalized) {
          case "daily" -> 1;
          case "biweekly", "fortnightly" -> 14;
          case "monthly" -> 30;
          case "quarterly" -> 90;
          default -> 7;
        };
    return LocalDateTime.now().plusDays(days);
  }

  private Product mapProduct(ResultSet rs) throws SQLException {
    return new Product(
        rs.getString("id"),
        rs.getString("sku"),
        rs.getString("name"),
        rs.getString("brand"),
        rs.getString("category"),
        rs.getBigDecimal("cost_usd"),
        rs.getString("currency"),
        rs.getTimestamp("updated_at").toLocalDateTime());
  }

  private List<ProductRow> readProductRows(MultipartFile file) {
    String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
    try {
      if (filename.endsWith(".xlsx") || filename.endsWith(".xls")) {
        List<ProductRow> rows = new ArrayList<>();
        try (var workbook = WorkbookFactory.create(file.getInputStream())) {
          var sheet = workbook.getSheetAt(0);
          for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
              continue;
            }
            rows.add(
                new ProductRow(
                    cell(row, 0),
                    cell(row, 1),
                    cell(row, 2),
                    cell(row, 3),
                    new BigDecimal(cell(row, 4).isBlank() ? "0" : cell(row, 4)),
                    cell(row, 5).isBlank() ? "USD" : cell(row, 5)));
          }
        }
        return rows;
      }

      try (BufferedReader reader =
          new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
        return reader
            .lines()
            .skip(1)
            .map(line -> line.split(",", -1))
            .filter(parts -> parts.length >= 5)
            .map(
                parts ->
                    new ProductRow(
                        parts[0].trim(),
                        parts[1].trim(),
                        parts.length > 2 ? parts[2].trim() : "",
                        parts.length > 3 ? parts[3].trim() : "",
                        new BigDecimal(parts[4].trim().isBlank() ? "0" : parts[4].trim()),
                        parts.length > 5 && !parts[5].trim().isBlank() ? parts[5].trim() : "USD"))
            .toList();
      }
    } catch (Exception exception) {
      throw new IllegalArgumentException("Failed to parse catalog file: " + exception.getMessage());
    }
  }

  private String cell(Row row, int index) {
    var cell = row.getCell(index);
    if (cell == null) {
      return "";
    }
    return switch (cell.getCellType()) {
      case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
      case BOOLEAN -> Boolean.toString(cell.getBooleanCellValue());
      case FORMULA -> cell.getCellFormula();
      default -> cell.getStringCellValue().trim();
    };
  }

  private String sourceDataMode(String url, String lastFetchStatus, int lastFetchEvidenceCount) {
    if (isPlaceholderUrl(url)) {
      return PLACEHOLDER_SOURCE_MODE;
    }
    if ("fetched".equals(lastFetchStatus) && lastFetchEvidenceCount > 0) {
      return LIVE_PUBLIC_SOURCE_MODE;
    }
    return UNVERIFIED_SOURCE_MODE;
  }

  private String sourceDataModeNote(String url, String lastFetchStatus, int lastFetchEvidenceCount) {
    if (isPlaceholderUrl(url)) {
      return "当前 URL 是 example.com 占位源，只用于验证源目录、源计划和页面闭环，不代表真实可抓取客户来源。";
    }
    if ("fetched".equals(lastFetchStatus) && lastFetchEvidenceCount > 0) {
      return "该源已完成公开页面抓取并沉淀证据页，可作为 LIVE_PUBLIC_EVIDENCE 的来源；联系方式仍需人工复核。";
    }
    return "该源尚未完成真实抓取、解析质量和联系方式有效性验证，不能直接等同于真实客户来源。";
  }

  private String sourceRecommendation(SourceItem source, int evidenceCount, String failureCategory) {
    if (PLACEHOLDER_SOURCE_MODE.equals(source.dataMode())) {
      return "这是占位源，不能产生真实客户；请晋升或新增非 example.com 的公开源。";
    }
    if ("rate_limited".equals(source.lastFetchStatus())) {
      return "该源刚刚刷新过，已触发限流；请等待下次刷新时间后再试。";
    }
    if ("failed".equals(source.lastFetchStatus())) {
      if ("NETWORK_OR_TIMEOUT".equals(failureCategory)) {
        return "网络或超时导致抓取失败；请检查源 URL 是否公开可访问、是否被站点防护拦截，必要时更换更开放的数据源。";
      }
      if ("SEARCH_RESULT_PAGE".equals(failureCategory)) {
        return "这是搜索结果页，不是稳定数据源；请把搜索结果中的具体目录、协会、采购公告或公司官网晋升为正式源。";
      }
      if ("NO_COMPANY_EVIDENCE".equals(failureCategory)) {
        return "检查源 URL 是否指向稳定公开目录；该源目前只抓到入口或列表，未进入公司详情页/项目详情页，需要补专用 Ajax/API/翻页解析器。";
      }
      return "检查源 URL 是否可访问、是否需要专用 Ajax/API 解析器，或更换更可信的公开源。";
    }
    if (evidenceCount <= 0) {
      return "还没有证据页；请先手动刷新源，或将更具体的候选源晋升后再运行获客。";
    }
    return "该源已有公开证据页；可运行获客，但联系方式仍需人工复核。";
  }

  private String channelLabelZh(String sourceType) {
    return switch (sourceType == null ? "" : sourceType.toLowerCase(Locale.ROOT)) {
      case "exhibition" -> "展会/展商目录";
      case "partner_locator" -> "厂商伙伴定位器";
      case "tender" -> "公开采购/招投标公告";
      case "association" -> "行业协会会员目录";
      case "company_directory" -> "公司目录";
      case "country_catalog" -> "国家/地区行业目录";
      case "search_plan" -> "搜索候选源计划";
      case "auto_discovered" -> "自动发现候选源";
      default -> "公开网页源";
    };
  }

  private List<String> targetCustomerLabelsZh(List<String> buyerRoles) {
    return translateList(
        buyerRoles,
        java.util.Map.ofEntries(
            java.util.Map.entry("system integrator", "系统集成商"),
            java.util.Map.entry("project contractor", "项目承包商"),
            java.util.Map.entry("epc contractor", "EPC工程商"),
            java.util.Map.entry("distributor", "经销商"),
            java.util.Map.entry("it distributor", "IT分销商"),
            java.util.Map.entry("reseller", "转售商"),
            java.util.Map.entry("solution provider", "解决方案商"),
            java.util.Map.entry("channel partner", "渠道伙伴"),
            java.util.Map.entry("value added reseller", "增值经销商"),
            java.util.Map.entry("network engineering contractor", "网络工程承包商"),
            java.util.Map.entry("enterprise it service provider", "企业IT服务商"),
            java.util.Map.entry("managed service provider", "托管服务商"),
            java.util.Map.entry("telecom contractor", "电信/ISP工程商"),
            java.util.Map.entry("procurement manager", "采购经理"),
            java.util.Map.entry("project owner", "项目业主"),
            java.util.Map.entry("government buyer", "政府采购方"),
            java.util.Map.entry("implementation partner", "实施服务商"),
            java.util.Map.entry("mssp", "安全托管服务商"),
            java.util.Map.entry("agency", "代理/服务机构"),
            java.util.Map.entry("consulting firm", "咨询公司")));
  }

  private List<String> industryLabelsZh(List<String> productTags) {
    return translateList(
        productTags,
        java.util.Map.ofEntries(
            java.util.Map.entry("network equipment", "网络设备"),
            java.util.Map.entry("ethernet switch", "交换机"),
            java.util.Map.entry("switch", "交换机"),
            java.util.Map.entry("router", "路由器"),
            java.util.Map.entry("firewall", "防火墙"),
            java.util.Map.entry("optical transceiver", "光模块"),
            java.util.Map.entry("business laptop", "商务笔记本"),
            java.util.Map.entry("desktop computer", "台式电脑"),
            java.util.Map.entry("enterprise pc", "企业电脑"),
            java.util.Map.entry("computer", "电脑/笔记本"),
            java.util.Map.entry("workstation", "工作站"),
            java.util.Map.entry("mobile device", "手机/移动终端"),
            java.util.Map.entry("tablet", "平板电脑"),
            java.util.Map.entry("ict equipment", "ICT设备"),
            java.util.Map.entry("server storage", "服务器/存储"),
            java.util.Map.entry("endpoint management", "终端管理"),
            java.util.Map.entry("network security", "网络安全"),
            java.util.Map.entry("cybersecurity", "网络安全"),
            java.util.Map.entry("cloud", "云服务"),
            java.util.Map.entry("infrastructure", "基础设施"),
            java.util.Map.entry("industrial", "工业设备"),
            java.util.Map.entry("software", "软件"),
            java.util.Map.entry("hardware", "硬件"),
            java.util.Map.entry("telecom", "通信/电信"),
            java.util.Map.entry("wireless", "无线通信"),
            java.util.Map.entry("construction materials", "建筑材料"),
            java.util.Map.entry("energy equipment", "能源设备"),
            java.util.Map.entry("medical equipment", "医疗设备"),
            java.util.Map.entry("office plugin", "办公插件")));
  }

  private List<String> translateList(List<String> values, java.util.Map<String, String> dictionary) {
    Set<String> translated = new LinkedHashSet<>();
    for (String value : values) {
      String key = value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
      translated.add(dictionary.getOrDefault(key, value));
    }
    return translated.stream().filter(item -> item != null && !item.isBlank()).limit(8).toList();
  }

  private String sourceDescriptionZh(
      String sourceType,
      List<String> countries,
      List<String> buyerRoles,
      List<String> productTags,
      List<String> scenarios,
      String dataMode,
      String dataModeNote) {
    String channel = channelLabelZh(sourceType);
    String targetCustomers = String.join("、", targetCustomerLabelsZh(buyerRoles).stream().limit(4).toList());
    String industries = String.join("、", industryLabelsZh(productTags).stream().limit(4).toList());
    String coverage = countries.isEmpty() ? "Global" : String.join("、", countries.stream().limit(5).toList());
    String scenario = scenarios.isEmpty() ? "市场摸排/伙伴发现" : String.join("、", scenarios.stream().limit(3).toList());
    return "渠道：" + channel
        + "；目标客户：" + (targetCustomers.isBlank() ? "待确认" : targetCustomers)
        + "；行业/产品：" + (industries.isBlank() ? "待确认" : industries)
        + "；覆盖地区：" + coverage
        + "；适用场景：" + scenario
        + "；真实性：" + dataMode + "，" + dataModeNote;
  }

  private boolean isPlaceholderUrl(String url) {
    return url == null || url.isBlank() || url.contains("example.com");
  }

  private boolean isSearchResultPageUrl(String url) {
    String normalized = valueOrDefault(url, "").toLowerCase(Locale.ROOT);
    return normalized.contains("google.com/search")
        || normalized.contains("bing.com/search")
        || normalized.contains("duckduckgo.com")
        || normalized.contains("yandex.com/search")
        || normalized.contains("/search?");
  }

  public void createCandidateSource(
      User user,
      String name,
      String url,
      List<String> countries,
      List<String> productTags,
      List<String> buyerRoles,
      List<String> scenarios) {
    createCandidateSource(
        user,
        name,
        url,
        countries,
        productTags,
        buyerRoles,
        scenarios,
        countries.isEmpty() ? "Global" : countries.getFirst(),
        productTags.isEmpty() ? "" : productTags.getFirst(),
        buyerRoles.isEmpty() ? "" : buyerRoles.getFirst(),
        scenarios.isEmpty() ? "" : scenarios.getFirst(),
        "",
        60,
        "规则生成的待审核候选源。");
  }

  public void createCandidateSource(
      User user,
      String name,
      String url,
      List<String> countries,
      List<String> productTags,
      List<String> buyerRoles,
      List<String> scenarios,
      String countryFocus,
      String productCategory,
      String buyerRoleFocus,
      String projectScenario,
      String discoveryQuery,
      int discoveryConfidence,
      String discoveryReason) {
    jdbc.update(
        """
        INSERT INTO source_registry (id, tenant_id, name, source_type, url, countries, product_tags, buyer_roles, scenarios,
                                     status, health_status, refresh_policy, refresh_timezone, refresh_cycle,
                                     country_focus, product_category, buyer_role_focus, project_scenario,
                                     discovery_query, discovery_confidence, discovery_reason, discovered_at,
                                     quality_score, is_candidate)
        VALUES (?, ?, ?, 'auto_discovered', ?, ?, ?, ?, ?, 'candidate', 'testing',
                'weekly_saturday_early_morning', 'UTC', 'weekly',
                ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, 68, TRUE)
        """,
        id("src"),
        user.tenantId(),
        name,
        url,
        join(countries),
        join(productTags),
        join(buyerRoles),
        join(scenarios),
        countryFocus,
        productCategory,
        buyerRoleFocus,
        projectScenario,
        discoveryQuery,
        discoveryConfidence,
        discoveryReason);
  }

  private record ProductRow(
      String sku, String name, String brand, String category, BigDecimal costUsd, String currency) {}

  private record SourceUpsert(
      String name,
      String sourceType,
      String url,
      List<String> countries,
      List<String> productTags,
      List<String> buyerRoles,
      List<String> scenarios,
      String refreshCycle,
      String refreshTimezone,
      int qualityScore) {}
}
