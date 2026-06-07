package com.salesintel.service;

import com.salesintel.model.Models.User;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SourceScheduler {
  private final JdbcTemplate jdbc;
  private final SourceFetchWorker sourceFetchWorker;
  private final boolean enabled;
  private final int batchSize;

  public SourceScheduler(
      JdbcTemplate jdbc,
      SourceFetchWorker sourceFetchWorker,
      @Value("${sales-intel.source-scheduler.enabled:true}") boolean enabled,
      @Value("${sales-intel.source-scheduler.batch-size:10}") int batchSize) {
    this.jdbc = jdbc;
    this.sourceFetchWorker = sourceFetchWorker;
    this.enabled = enabled;
    this.batchSize = batchSize;
  }

  @Scheduled(fixedDelayString = "${sales-intel.source-scheduler.fixed-delay-ms:300000}")
  public void runScheduledRefresh() {
    if (enabled) {
      refreshDueSources();
    }
  }

  public int refreshDueSources() {
    List<DueSource> dueSources =
        jdbc.query(
            """
            SELECT s.id, s.tenant_id, s.source_type
            FROM source_registry s
            WHERE s.is_candidate = FALSE
              AND s.status = 'formal'
              AND s.source_type NOT LIKE 'search_plan%'
              AND s.url NOT LIKE '%google.com/search%'
              AND s.url NOT LIKE '%bing.com/search%'
              AND s.url NOT LIKE '%duckduckgo.com/%'
              AND s.url NOT LIKE '%yandex.com/search%'
              AND s.next_refresh_at IS NOT NULL
              AND s.next_refresh_at <= ?
              AND NOT EXISTS (
                SELECT 1
                FROM source_fetch_jobs j
                WHERE j.tenant_id = s.tenant_id
                  AND j.source_id = s.id
                  AND j.status = 'running'
              )
            ORDER BY s.next_refresh_at ASC
            LIMIT ?
            """,
            (rs, rowNum) -> mapDueSource(rs),
            LocalDateTime.now(),
            Math.max(batchSize * 3, batchSize));
    dueSources = applySourceTypeQueueCaps(dueSources);
    int refreshed = 0;
    for (DueSource source : dueSources) {
      sourceFetchWorker.refresh(systemUser(source.tenantId()), source.id(), "scheduled");
      refreshed++;
    }
    return refreshed;
  }

  private DueSource mapDueSource(ResultSet rs) throws SQLException {
    return new DueSource(rs.getString("id"), rs.getString("tenant_id"), rs.getString("source_type"));
  }

  private List<DueSource> applySourceTypeQueueCaps(List<DueSource> dueSources) {
    Map<String, Integer> caps =
        Map.of(
            "tender", 3,
            "partner_locator", 2,
            "exhibition", 2,
            "association", 2,
            "company_directory", 2,
            "country_catalog", 2);
    Map<String, Integer> counts = new java.util.HashMap<>();
    List<DueSource> selected = new ArrayList<>();
    for (DueSource source : dueSources) {
      if (selected.size() >= batchSize) {
        break;
      }
      String type = source.sourceType() == null ? "" : source.sourceType().toLowerCase(Locale.ROOT);
      int cap = caps.getOrDefault(type, 1);
      int used = counts.getOrDefault(type, 0);
      if (used >= cap) {
        continue;
      }
      selected.add(source);
      counts.put(type, used + 1);
    }
    return selected;
  }

  private User systemUser(String tenantId) {
    return new User("system_source_scheduler", tenantId, "Source Scheduler", "system", List.of("system"));
  }

  private record DueSource(String id, String tenantId, String sourceType) {}
}
