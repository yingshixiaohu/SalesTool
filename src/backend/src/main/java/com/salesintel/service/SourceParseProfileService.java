package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.SourceParsePreview;
import com.salesintel.model.Models.SourceParseProfile;
import com.salesintel.model.Models.SourceParseProfileRequest;
import com.salesintel.model.Models.User;
import com.salesintel.service.PublicSourceFetcher.ParseProfile;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class SourceParseProfileService {
  private final JdbcTemplate jdbc;

  public SourceParseProfileService(JdbcTemplate jdbc, PublicSourceFetcher fetcher) {
    this.jdbc = jdbc;
  }

  public SourceParseProfile saveProfile(User user, String sourceId, SourceParseProfileRequest request) {
    String profileId = id("parse");
    jdbc.update(
        """
        INSERT INTO source_parse_profiles
          (id, tenant_id, source_id, name, status, source_type, list_item_selector,
           company_name_selector, website_selector, excerpt_selector, contact_regex,
           pagination_selector, detail_link_selector, min_expected_items)
        VALUES (?, ?, ?, ?, 'disabled', ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        profileId,
        user.tenantId(),
        sourceId,
        valueOrDefault(request.name(), "Community parse profile"),
        valueOrDefault(request.sourceType(), "community_stub"),
        valueOrDefault(request.listItemSelector(), ""),
        valueOrDefault(request.companyNameSelector(), ""),
        valueOrDefault(request.websiteSelector(), ""),
        valueOrDefault(request.excerptSelector(), ""),
        valueOrDefault(request.contactRegex(), ""),
        valueOrDefault(request.paginationSelector(), ""),
        valueOrDefault(request.detailLinkSelector(), ""),
        request.minExpectedItems() == null ? 1 : request.minExpectedItems());
    return profiles(user, sourceId).stream().filter(item -> item.id().equals(profileId)).findFirst().orElseThrow();
  }

  public List<SourceParseProfile> profiles(User user, String sourceId) {
    return jdbc.query(
        """
        SELECT id, source_id, name, status, source_type, list_item_selector, company_name_selector,
               website_selector, excerpt_selector, contact_regex, pagination_selector,
               detail_link_selector, min_expected_items, created_at, updated_at
        FROM source_parse_profiles
        WHERE tenant_id = ? AND source_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) -> mapProfile(rs),
        user.tenantId(),
        sourceId);
  }

  public SourceParsePreview preview(User user, String sourceId) {
    return new SourceParsePreview(
        sourceId,
        "",
        "community_stub",
        0,
        "社区版不包含商业解析器预览实现；请接入自有解析器或私有版核心。",
        List.of());
  }

  public Optional<ParseProfile> activeFetcherProfile(String tenantId, String sourceId) {
    return Optional.empty();
  }

  private SourceParseProfile mapProfile(ResultSet rs) throws SQLException {
    return new SourceParseProfile(
        rs.getString("id"),
        rs.getString("source_id"),
        rs.getString("name"),
        rs.getString("status"),
        rs.getString("source_type"),
        rs.getString("list_item_selector"),
        rs.getString("company_name_selector"),
        rs.getString("website_selector"),
        rs.getString("excerpt_selector"),
        rs.getString("contact_regex"),
        rs.getString("pagination_selector"),
        rs.getString("detail_link_selector"),
        rs.getInt("min_expected_items"),
        rs.getTimestamp("created_at").toLocalDateTime(),
        rs.getTimestamp("updated_at").toLocalDateTime());
  }
}
