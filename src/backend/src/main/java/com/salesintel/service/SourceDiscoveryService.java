package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.join;
import static com.salesintel.service.DataSupport.split;
import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.SourceDiscoveryJob;
import com.salesintel.model.Models.SourceDiscoveryRequest;
import com.salesintel.model.Models.User;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SourceDiscoveryService {
  private final JdbcTemplate jdbc;
  private final SourceSearchClient sourceSearchClient;

  public SourceDiscoveryService(
      JdbcTemplate jdbc,
      LeadDictionaryService leadDictionaryService,
      SourceSearchClient sourceSearchClient) {
    this.jdbc = jdbc;
    this.sourceSearchClient = sourceSearchClient;
  }

  @Transactional
  public SourceDiscoveryJob createJob(User user, SourceDiscoveryRequest request) {
    String country = valueOrDefault(request.country(), "Global");
    String productProfile = valueOrDefault(request.productProfileZh(), "");
    List<String> queries =
        List.of(
            country + " " + productProfile + " distributor directory",
            country + " " + productProfile + " system integrator");
    var searchBatch = sourceSearchClient.search(queries, new SourceSearchClient.SearchContext(country, productProfile));
    String jobId = id("srcdisc");
    jdbc.update(
        """
        INSERT INTO source_discovery_jobs
          (id, tenant_id, user_id, country, product_profile_zh, buyer_roles_zh, project_scenarios_zh,
           exclude_terms_zh, discovery_queries, status, candidate_count, search_provider,
           expanded_url_count, filtered_url_count, message, finished_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'completed', 0, ?, ?, ?, ?, CURRENT_TIMESTAMP)
        """,
        jobId,
        user.tenantId(),
        user.id(),
        country,
        productProfile,
        join(request.buyerRolesZh()),
        join(request.projectScenariosZh()),
        join(request.excludeTermsZh()),
        join(queries),
        searchBatch.provider(),
        searchBatch.expandedUrlCount(),
        searchBatch.filteredUrlCount(),
        searchBatch.message());
    return job(user, jobId);
  }

  public List<SourceDiscoveryJob> jobs(User user) {
    return jdbc.query(
        """
        SELECT id, country, product_profile_zh, buyer_roles_zh, project_scenarios_zh, exclude_terms_zh,
               discovery_queries, status, candidate_count, search_provider, expanded_url_count, filtered_url_count,
               message, created_at, finished_at
        FROM source_discovery_jobs
        WHERE tenant_id = ?
        ORDER BY created_at DESC
        LIMIT 30
        """,
        (rs, rowNum) -> mapJob(rs),
        user.tenantId());
  }

  private SourceDiscoveryJob job(User user, String jobId) {
    return jdbc.queryForObject(
        """
        SELECT id, country, product_profile_zh, buyer_roles_zh, project_scenarios_zh, exclude_terms_zh,
               discovery_queries, status, candidate_count, search_provider, expanded_url_count, filtered_url_count,
               message, created_at, finished_at
        FROM source_discovery_jobs
        WHERE tenant_id = ? AND id = ?
        """,
        (rs, rowNum) -> mapJob(rs),
        user.tenantId(),
        jobId);
  }

  private SourceDiscoveryJob mapJob(ResultSet rs) throws SQLException {
    return new SourceDiscoveryJob(
        rs.getString("id"),
        rs.getString("country"),
        rs.getString("product_profile_zh"),
        split(rs.getString("buyer_roles_zh")),
        split(rs.getString("project_scenarios_zh")),
        split(rs.getString("exclude_terms_zh")),
        split(rs.getString("discovery_queries")),
        rs.getString("status"),
        rs.getInt("candidate_count"),
        rs.getString("search_provider"),
        rs.getInt("expanded_url_count"),
        rs.getInt("filtered_url_count"),
        rs.getString("message"),
        rs.getTimestamp("created_at").toLocalDateTime(),
        rs.getTimestamp("finished_at") == null ? null : rs.getTimestamp("finished_at").toLocalDateTime());
  }
}
