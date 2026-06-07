package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;

import com.salesintel.model.Models.SourceRefreshResult;
import com.salesintel.model.Models.User;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SourceFetchWorker {
  private static final Duration MANUAL_REFRESH_THROTTLE = Duration.ofMinutes(5);
  private static final String CATEGORY_PLACEHOLDER = "PLACEHOLDER_SOURCE";
  private static final String CATEGORY_NETWORK = "NETWORK_OR_TIMEOUT";
  private static final String CATEGORY_RATE_LIMITED = "RATE_LIMITED";
  private static final String CATEGORY_SEARCH_PAGE = "SEARCH_RESULT_PAGE";
  private static final String CATEGORY_OK = "";

  private final JdbcTemplate jdbc;
  private final PublicSourceFetcher fetcher;
  private final ContactVerificationService contactVerificationService;
  private final SourceParseProfileService sourceParseProfileService;

  public SourceFetchWorker(
      JdbcTemplate jdbc,
      PublicSourceFetcher fetcher,
      ContactVerificationService contactVerificationService,
      SourceParseProfileService sourceParseProfileService) {
    this.jdbc = jdbc;
    this.fetcher = fetcher;
    this.contactVerificationService = contactVerificationService;
    this.sourceParseProfileService = sourceParseProfileService;
  }

  @Transactional
  public SourceRefreshResult refresh(User user, String sourceId, String triggerType) {
    SourceForFetch source =
        jdbc.queryForObject(
            """
            SELECT id, tenant_id, url, source_type, refresh_policy, refresh_timezone, refresh_cycle
            FROM source_registry
            WHERE tenant_id = ? AND id = ?
            """,
            (rs, rowNum) -> mapSourceForFetch(rs),
            user.tenantId(),
            sourceId);
    if (source == null) {
      throw new IllegalArgumentException("Source not found");
    }

    Optional<String> runningJobId = runningJobId(user.tenantId(), sourceId);
    if (runningJobId.isPresent()) {
      return alreadyRunning(sourceId, runningJobId.get());
    }
    if (isRateLimited(user.tenantId(), sourceId, triggerType)) {
      return rateLimited(user.tenantId(), sourceId, source);
    }

    String jobId = id("srcjob");
    if (!tryAcquireLock(user.tenantId(), sourceId, jobId)) {
      return alreadyRunning(sourceId, runningJobId(user.tenantId(), sourceId).orElse(jobId));
    }

    try {
      LocalDateTime startedAt = LocalDateTime.now();
      jdbc.update(
          """
          INSERT INTO source_fetch_jobs (id, tenant_id, source_id, status, trigger_type, started_at, error_message)
          VALUES (?, ?, ?, 'running', ?, ?, '')
          """,
          jobId,
          user.tenantId(),
          sourceId,
          triggerType,
          startedAt);

      if (isPlaceholderUrl(source.url())) {
        String message = "当前 URL 是 example.com 占位源，本次刷新已跳过，不会生成真实客户或证据页。";
        finishJob(user.tenantId(), sourceId, jobId, "skipped", message, CATEGORY_PLACEHOLDER, 0, source);
        return new SourceRefreshResult(sourceId, "skipped", LocalDateTime.now(), jobId, message, 0);
      }
      if (source.sourceType().startsWith("search_plan") || failureCategory(source.url(), "").equals(CATEGORY_SEARCH_PAGE)) {
        String message = "搜索结果页/搜索计划不是稳定公开源，本次刷新已跳过；请先晋升具体目录、协会、展会或采购公告 URL。";
        finishJob(user.tenantId(), sourceId, jobId, "skipped", message, CATEGORY_SEARCH_PAGE, 0, source);
        return new SourceRefreshResult(sourceId, "skipped", LocalDateTime.now(), jobId, message, 0);
      }

      List<PublicSourceFetcher.FetchedPage> pages =
          sourceParseProfileService
              .activeFetcherProfile(user.tenantId(), sourceId)
              .map(profile -> fetcher.fetchEvidencePages(source.url(), 5, profile))
              .orElseGet(() -> fetcher.fetchEvidencePages(source.url(), 5));
      if (pages.isEmpty()) {
        String message = "公开页面抓取失败或页面内容为空，未生成证据页。";
        finishJob(user.tenantId(), sourceId, jobId, "failed", message, failureCategory(source.url(), message), 0, source);
        return new SourceRefreshResult(sourceId, "failed", LocalDateTime.now(), jobId, message, 0);
      }

      int evidenceCount = 0;
      for (PublicSourceFetcher.FetchedPage fetchedPage : pages) {
        upsertEvidencePage(user.tenantId(), sourceId, fetchedPage);
        evidenceCount++;
      }

      finishJob(user.tenantId(), sourceId, jobId, "fetched", "", CATEGORY_OK, evidenceCount, source);
      return new SourceRefreshResult(sourceId, "fetched", LocalDateTime.now(), jobId, "", evidenceCount);
    } finally {
      releaseLock(user.tenantId(), sourceId, jobId);
    }
  }

  private SourceRefreshResult alreadyRunning(String sourceId, String jobId) {
    return new SourceRefreshResult(
        sourceId,
        "already_running",
        LocalDateTime.now(),
        jobId,
        "该公开源已有抓取任务正在执行，本次刷新未重复创建任务。",
        0);
  }

  private SourceRefreshResult rateLimited(String tenantId, String sourceId, SourceForFetch source) {
    String jobId = id("srcjob");
    String message = "该公开源刚刚刷新过，已触发源级限流；请等待几分钟或到下次刷新时间后再试。";
    jdbc.update(
        """
        INSERT INTO source_fetch_jobs
          (id, tenant_id, source_id, status, trigger_type, started_at, finished_at, error_message, failure_category, retry_count)
        VALUES (?, ?, ?, 'rate_limited', 'manual', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?, 0)
        """,
        jobId,
        tenantId,
        sourceId,
        message,
        CATEGORY_RATE_LIMITED);
    jdbc.update(
        """
        UPDATE source_registry
        SET last_refreshed_at = CURRENT_TIMESTAMP,
            next_refresh_at = ?,
            last_fetch_status = 'rate_limited',
            last_fetch_error = ?,
            last_fetch_job_id = ?
        WHERE tenant_id = ? AND id = ?
        """,
        LocalDateTime.now().plus(MANUAL_REFRESH_THROTTLE),
        message,
        jobId,
        tenantId,
        sourceId);
    return new SourceRefreshResult(sourceId, "rate_limited", LocalDateTime.now(), jobId, message, 0);
  }

  private void upsertEvidencePage(
      String tenantId, String sourceId, PublicSourceFetcher.FetchedPage fetchedPage) {
    String evidenceId =
        jdbc
            .query(
                """
                SELECT id
                FROM lead_evidence_pages
                WHERE tenant_id = ? AND source_id = ? AND url = ?
                """,
                (rs, rowNum) -> rs.getString("id"),
                tenantId,
                sourceId,
                fetchedPage.url())
            .stream()
            .findFirst()
            .orElse(id("evi"));
    int updated =
        jdbc.update(
            """
            UPDATE lead_evidence_pages
            SET page_title = ?, excerpt = ?, contact_source = ?, data_mode = 'PUBLIC_PAGE_EVIDENCE',
                fetched_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND source_id = ? AND url = ?
            """,
            fetchedPage.title(),
            fetchedPage.excerpt(),
            fetchedPage.contactSource(),
            tenantId,
            sourceId,
            fetchedPage.url());
    if (updated == 0) {
      jdbc.update(
          """
          INSERT INTO lead_evidence_pages (id, tenant_id, lead_id, source_id, url, page_title, excerpt, contact_source, data_mode)
          VALUES (?, ?, NULL, ?, ?, ?, ?, ?, 'PUBLIC_PAGE_EVIDENCE')
          """,
          evidenceId,
          tenantId,
          sourceId,
          fetchedPage.url(),
          fetchedPage.title(),
          fetchedPage.excerpt(),
          fetchedPage.contactSource());
    }
    contactVerificationService.verifyAndSave(tenantId, sourceId, evidenceId, fetchedPage.contactSource());
  }

  private void finishJob(
      String tenantId,
      String sourceId,
      String jobId,
      String status,
      String errorMessage,
      String failureCategory,
      int evidenceCount,
      SourceForFetch source) {
    int retryCount = retryCount(tenantId, sourceId, status);
    jdbc.update(
        """
        UPDATE source_fetch_jobs
        SET status = ?, finished_at = CURRENT_TIMESTAMP, error_message = ?, failure_category = ?, retry_count = ?
        WHERE id = ? AND tenant_id = ?
        """,
        status,
        errorMessage == null ? "" : errorMessage,
        failureCategory == null ? "" : failureCategory,
        retryCount,
        jobId,
        tenantId);
    jdbc.update(
        """
        UPDATE source_registry
        SET health_status = ?, last_refreshed_at = CURRENT_TIMESTAMP,
            next_refresh_at = ?, last_fetch_status = ?, last_fetch_error = ?,
            last_fetch_job_id = ?, last_fetch_evidence_count = ?
        WHERE tenant_id = ? AND id = ?
        """,
        switch (status) {
          case "fetched" -> "healthy";
          case "skipped" -> "skipped";
          default -> "failed";
        },
        nextRefreshAt(source, status, retryCount),
        status,
        errorMessage == null ? "" : errorMessage,
        jobId,
        evidenceCount,
        tenantId,
        sourceId);
  }

  private int retryCount(String tenantId, String sourceId, String status) {
    if ("fetched".equals(status) || "skipped".equals(status)) {
      return 0;
    }
    return jdbc
        .query(
            """
            SELECT retry_count
            FROM source_fetch_jobs
            WHERE tenant_id = ? AND source_id = ? AND status = 'failed'
            ORDER BY created_at DESC
            LIMIT 1
            """,
            (rs, rowNum) -> rs.getInt("retry_count"),
            tenantId,
            sourceId)
        .stream()
        .findFirst()
        .map(value -> Math.min(value + 1, 8))
        .orElse(1);
  }

  private LocalDateTime nextRefreshAt(SourceForFetch source, String status, int retryCount) {
    if ("failed".equals(status)) {
      long minutes = Math.min(60L * 24L, (long) Math.pow(2, Math.max(0, retryCount - 1)) * 10L);
      return LocalDateTime.now().plusMinutes(minutes);
    }
    if (source.refreshPolicy() != null && source.refreshPolicy().contains("weekly_saturday_early_morning")) {
      return nextWeeklySaturdayEarlyMorning(source.refreshTimezone());
    }
    int days =
        switch (source.refreshCycle() == null ? "" : source.refreshCycle()) {
          case "daily" -> 1;
          case "biweekly" -> 14;
          case "monthly" -> 30;
          default -> source.refreshPolicy() != null && source.refreshPolicy().contains("daily") ? 1 : 7;
        };
    return LocalDateTime.now().plusDays(days);
  }

  private LocalDateTime nextWeeklySaturdayEarlyMorning(String timezone) {
    ZoneId zone;
    try {
      zone = ZoneId.of(timezone == null || timezone.isBlank() ? "UTC" : timezone);
    } catch (Exception exception) {
      zone = ZoneId.of("UTC");
    }
    ZonedDateTime now = ZonedDateTime.now(zone);
    ZonedDateTime next = now.with(DayOfWeek.SATURDAY).with(LocalTime.of(2, 0));
    if (!next.isAfter(now)) {
      next = next.plusWeeks(1);
    }
    return next.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
  }

  private SourceForFetch mapSourceForFetch(ResultSet rs) throws SQLException {
    return new SourceForFetch(
        rs.getString("id"),
        rs.getString("tenant_id"),
        rs.getString("url"),
        rs.getString("source_type"),
        rs.getString("refresh_policy"),
        rs.getString("refresh_timezone"),
        rs.getString("refresh_cycle"));
  }

  private Optional<String> runningJobId(String tenantId, String sourceId) {
    return jdbc
        .query(
            """
            SELECT id
            FROM source_fetch_jobs
            WHERE tenant_id = ? AND source_id = ? AND status = 'running'
            ORDER BY started_at DESC
            LIMIT 1
            """,
            (rs, rowNum) -> rs.getString("id"),
            tenantId,
            sourceId)
        .stream()
        .findFirst();
  }

  private boolean isRateLimited(String tenantId, String sourceId, String triggerType) {
    if (!"manual".equals(triggerType)) {
      return false;
    }
    return jdbc
        .query(
            """
            SELECT finished_at
            FROM source_fetch_jobs
            WHERE tenant_id = ? AND source_id = ? AND status = 'fetched' AND finished_at IS NOT NULL
            ORDER BY finished_at DESC
            LIMIT 1
            """,
            (rs, rowNum) -> rs.getTimestamp("finished_at").toLocalDateTime(),
            tenantId,
            sourceId)
        .stream()
        .findFirst()
        .map(finishedAt -> finishedAt.isAfter(LocalDateTime.now().minus(MANUAL_REFRESH_THROTTLE)))
        .orElse(false);
  }

  private boolean tryAcquireLock(String tenantId, String sourceId, String jobId) {
    try {
      jdbc.update(
          """
          INSERT INTO source_fetch_locks (tenant_id, source_id, job_id)
          VALUES (?, ?, ?)
          """,
          tenantId,
          sourceId,
          jobId);
      return true;
    } catch (DuplicateKeyException exception) {
      return false;
    }
  }

  private void releaseLock(String tenantId, String sourceId, String jobId) {
    jdbc.update(
        """
        DELETE FROM source_fetch_locks
        WHERE tenant_id = ? AND source_id = ? AND job_id = ?
        """,
        tenantId,
        sourceId,
        jobId);
  }

  private boolean isPlaceholderUrl(String url) {
    return url == null || url.isBlank() || url.contains("example.com");
  }

  private String failureCategory(String url, String message) {
    String normalized = (url + " " + message).toLowerCase();
    if (isPlaceholderUrl(url)) {
      return CATEGORY_PLACEHOLDER;
    }
    if (normalized.contains("google.com/search")
        || normalized.contains("bing.com/search")
        || normalized.contains("duckduckgo.com")
        || normalized.contains("search?q=")) {
      return "SEARCH_RESULT_PAGE";
    }
    if (normalized.contains("directory")
        || normalized.contains("locator")
        || normalized.contains("exhibitor")
        || normalized.contains("partner")) {
      return "NO_COMPANY_EVIDENCE";
    }
    return CATEGORY_NETWORK;
  }

  private record SourceForFetch(
      String id,
      String tenantId,
      String url,
      String sourceType,
      String refreshPolicy,
      String refreshTimezone,
      String refreshCycle) {}
}
