package com.salesintel.service;

import static com.salesintel.service.DataSupport.evidenceFromJson;
import static com.salesintel.service.DataSupport.evidenceJson;
import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.join;
import static com.salesintel.service.DataSupport.split;
import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.DiscoveryRequest;
import com.salesintel.model.Models.DiscoveryResponse;
import com.salesintel.model.Models.DiscoveryRun;
import com.salesintel.model.Models.DiscoveryStats;
import com.salesintel.model.Models.Evidence;
import com.salesintel.model.Models.EvidenceFilterReason;
import com.salesintel.model.Models.EvidenceFilterReport;
import com.salesintel.model.Models.EvidenceFilterSample;
import com.salesintel.model.Models.ExportFile;
import com.salesintel.model.Models.Lead;
import com.salesintel.model.Models.LeadFeedback;
import com.salesintel.model.Models.LeadFeedbackRequest;
import com.salesintel.model.Models.LeadFollowUp;
import com.salesintel.model.Models.LeadFollowUpRequest;
import com.salesintel.model.Models.LeadReviewUpdate;
import com.salesintel.model.Models.ProductProfile;
import com.salesintel.model.Models.SourcePlanItem;
import com.salesintel.model.Models.SourceReadinessSummary;
import com.salesintel.model.Models.User;
import java.io.ByteArrayOutputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class LeadService {
  private static final String REAL_EVIDENCE_REQUIRED_MODE = "REAL_EVIDENCE_REQUIRED";
  private static final String COMMUNITY_NOTE =
      "社区版不包含商业线索评分和专用公开源解析核心。本次仅生成源准备诊断，不生成规则假客户。";

  private final JdbcTemplate jdbc;
  private final AuthService authService;
  private final LeadDictionaryService leadDictionaryService;
  private final ExportFileStorage exportFileStorage;

  public LeadService(
      JdbcTemplate jdbc,
      AuthService authService,
      LibraryService libraryService,
      SourceFetchWorker sourceFetchWorker,
      ContactVerificationService contactVerificationService,
      LeadDictionaryService leadDictionaryService,
      ExportFileStorage exportFileStorage) {
    this.jdbc = jdbc;
    this.authService = authService;
    this.leadDictionaryService = leadDictionaryService;
    this.exportFileStorage = exportFileStorage;
  }

  public List<ProductProfile> profiles(User user) {
    return jdbc.query(
        """
        SELECT id, name, product_description, region, buyer_roles, scenarios, excluded_terms
        FROM product_profiles
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) ->
            new ProductProfile(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("product_description"),
                rs.getString("region"),
                split(rs.getString("buyer_roles")),
                split(rs.getString("scenarios")),
                split(rs.getString("excluded_terms"))),
        user.tenantId(),
        user.id());
  }

  public ProductProfile saveProfile(User user, ProductProfile profile) {
    leadDictionaryService.learnProductTerm(user, profile.productDescription());
    leadDictionaryService.learnProfileTerms(user, profile.buyerRoles(), profile.scenarios(), profile.excludedTerms());
    String profileId = valueOrDefault(profile.id(), id("profile"));
    int updated =
        jdbc.update(
            """
            UPDATE product_profiles
            SET name = ?, product_description = ?, region = ?, buyer_roles = ?, scenarios = ?, excluded_terms = ?
            WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
            """,
            valueOrDefault(profile.name(), "Default Product Profile"),
            valueOrDefault(profile.productDescription(), ""),
            valueOrDefault(profile.region(), "Global"),
            join(profile.buyerRoles()),
            join(profile.scenarios()),
            join(profile.excludedTerms()),
            user.tenantId(),
            user.id(),
            profileId);
    if (updated == 0) {
      jdbc.update(
          """
          INSERT INTO product_profiles
            (id, tenant_id, owner_user_id, name, product_description, region, buyer_roles, scenarios, excluded_terms)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
          """,
          profileId,
          user.tenantId(),
          user.id(),
          valueOrDefault(profile.name(), "Default Product Profile"),
          valueOrDefault(profile.productDescription(), ""),
          valueOrDefault(profile.region(), "Global"),
          join(profile.buyerRoles()),
          join(profile.scenarios()),
          join(profile.excludedTerms()));
    }
    authService.audit(user, "product_profile_save", profileId, "Saved product profile");
    return profiles(user).stream().filter(item -> item.id().equals(profileId)).findFirst().orElseThrow();
  }

  public DiscoveryResponse createRun(User user, DiscoveryRequest request) {
    String runId = id("run");
    ProductProfile profile = resolveProfile(user, request);
    jdbc.update(
        """
        INSERT INTO discovery_runs
          (id, tenant_id, owner_user_id, product_description, region, buyer_roles, scenarios, status,
           seed_companies, high_score_leads, reachable_leads, convertible_leads)
        VALUES (?, ?, ?, ?, ?, ?, ?, 'completed', 0, 0, 0, 0)
        """,
        runId,
        user.tenantId(),
        user.id(),
        profile.productDescription(),
        profile.region(),
        join(profile.buyerRoles()),
        join(profile.scenarios()));
    jdbc.update(
        """
        INSERT INTO source_plan_items
          (id, run_id, source_id, name, source_type, url, status, reason, data_mode, data_mode_note,
           evidence_pages, last_fetch_status, last_fetch_error, diagnostic_note, next_action)
        VALUES (?, ?, '', 'Community Edition Source Plan', 'search_plan', '', 'needs_private_connector',
                '社区版保留源计划入口，但不包含商业获客核心。', ?, ?, 0, 'not_started', '',
                '公开仓库不提供深度源解析和线索评分算法。', '接入自有公开源连接器，或使用私有版核心。')
        """,
        id("plan"),
        runId,
        REAL_EVIDENCE_REQUIRED_MODE,
        COMMUNITY_NOTE);
    authService.audit(user, "lead_discovery_run", runId, "Created community discovery run");
    return new DiscoveryResponse(runId, "completed");
  }

  public DiscoveryRun getRun(User user, String runId) {
    DiscoveryStats stats =
        jdbc.query(
                """
                SELECT seed_companies, high_score_leads, reachable_leads, convertible_leads
                FROM discovery_runs
                WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
                """,
                (rs, rowNum) ->
                    new DiscoveryStats(
                        rs.getInt("seed_companies"),
                        rs.getInt("high_score_leads"),
                        rs.getInt("reachable_leads"),
                        rs.getInt("convertible_leads")),
                user.tenantId(),
                user.id(),
                runId)
            .stream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Discovery run not found"));
    List<SourcePlanItem> plan =
        jdbc.query(
            """
            SELECT source_id, name, source_type, url, status, reason, data_mode, data_mode_note,
                   evidence_pages, last_fetch_status, last_fetch_error, diagnostic_note, next_action
            FROM source_plan_items
            WHERE run_id = ?
            ORDER BY name
            """,
            (rs, rowNum) ->
                new SourcePlanItem(
                    rs.getString("source_id"),
                    rs.getString("name"),
                    rs.getString("source_type"),
                    rs.getString("url"),
                    rs.getString("status"),
                    rs.getString("reason"),
                    rs.getString("data_mode"),
                    rs.getString("data_mode_note"),
                    rs.getInt("evidence_pages"),
                    rs.getString("last_fetch_status"),
                    rs.getString("last_fetch_error"),
                    rs.getString("diagnostic_note"),
                    rs.getString("next_action")),
            runId);
    EvidenceFilterReport report =
        new EvidenceFilterReport(
            0,
            0,
            0,
            List.of(
                new EvidenceFilterReason(
                    "COMMUNITY_CORE_NOT_INCLUDED",
                    "社区版未包含商业获客核心",
                    1,
                    "公开仓库只提供可运行基础流程，不提供深度线索评分、真实源扩展和专用解析策略。",
                    "使用私有版核心，或自行实现合规源连接器。")),
            List.of());
    SourceReadinessSummary readiness =
        new SourceReadinessSummary(
            plan.size(),
            0,
            0,
            0,
            0,
            0,
            plan.size(),
            "ONLY_SEARCH_PLAN",
            "社区版没有启用商业源解析核心",
            "接入自有公开源、搜索 API 或私有版核心后再运行正式获客。");
    return new DiscoveryRun(
        runId,
        "completed",
        REAL_EVIDENCE_REQUIRED_MODE,
        COMMUNITY_NOTE,
        stats,
        readiness,
        report,
        plan,
        leads(user, runId));
  }

  public String convertLead(User user, String leadId) {
    Lead lead = findLead(user, leadId);
    String inquiryId = id("inq");
    jdbc.update(
        """
        INSERT INTO inquiries (id, tenant_id, owner_user_id, customer_company, country, source, status, urgent, raw_text, source_context)
        VALUES (?, ?, ?, ?, ?, 'lead_discovery', 'pending_quote', FALSE, ?, ?)
        """,
        inquiryId,
        user.tenantId(),
        user.id(),
        lead.companyName(),
        lead.region(),
        "Converted from lead: " + lead.summary(),
        evidenceJson(lead.evidence()));
    jdbc.update("UPDATE leads SET converted = TRUE WHERE id = ?", leadId);
    authService.audit(user, "lead_convert_inquiry", leadId, "Converted lead to inquiry " + inquiryId);
    return inquiryId;
  }

  public Lead updateLeadStatus(User user, String leadId, LeadReviewUpdate update) {
    String status = valueOrDefault(update.status(), "待审核");
    int updated =
        jdbc.update(
            """
            UPDATE leads SET status = ?
            WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
            """,
            status,
            user.tenantId(),
            user.id(),
            leadId);
    if (updated == 0) {
      throw new IllegalArgumentException("Lead not found");
    }
    authService.audit(user, "lead_status_update", leadId, "Updated lead status to " + status);
    return findLead(user, leadId);
  }

  public LeadFeedback saveFeedback(User user, String leadId, LeadFeedbackRequest request) {
    Lead lead = findLead(user, leadId);
    String feedbackId = id("lfb");
    String evidenceUrl =
        lead.evidence().stream()
            .filter(item -> "证据 URL".equals(item.label()))
            .map(Evidence::text)
            .findFirst()
            .orElse(lead.website());
    jdbc.update(
        """
        INSERT INTO lead_feedback (id, tenant_id, owner_user_id, lead_id, evidence_url, feedback_type, note)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        feedbackId,
        user.tenantId(),
        user.id(),
        leadId,
        evidenceUrl,
        valueOrDefault(request.feedbackType(), "待复核"),
        valueOrDefault(request.note(), ""));
    authService.audit(user, "lead_feedback_save", leadId, "Saved lead feedback");
    return jdbc.queryForObject(
        """
        SELECT id, lead_id, evidence_url, feedback_type, note, created_at
        FROM lead_feedback
        WHERE id = ?
        """,
        (rs, rowNum) ->
            new LeadFeedback(
                rs.getString("id"),
                rs.getString("lead_id"),
                rs.getString("evidence_url"),
                rs.getString("feedback_type"),
                rs.getString("note"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        feedbackId);
  }

  public ExportFile exportLeads(User user, String runId) {
    DiscoveryRun run = getRun(user, runId);
    String fileId = id("file");
    exportFileStorage.save(
        user,
        fileId,
        "leads-" + runId + ".xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        leadWorkbook(run));
    authService.audit(user, "lead_export", runId, "Exported lead discovery result " + fileId);
    return new ExportFile(fileId, "/api/files/" + fileId + "/download");
  }

  public LeadFollowUp addFollowUp(User user, String leadId, LeadFollowUpRequest request) {
    Lead lead = findLead(user, leadId);
    String followUpId = id("lfu");
    jdbc.update(
        """
        INSERT INTO lead_followups
          (id, tenant_id, owner_user_id, lead_id, channel, status, content, next_follow_up_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """,
        followUpId,
        user.tenantId(),
        user.id(),
        leadId,
        valueOrDefault(request.channel(), "manual"),
        valueOrDefault(request.status(), lead.status()),
        valueOrDefault(request.content(), ""),
        null);
    authService.audit(user, "lead_followup_save", leadId, "Saved lead follow-up");
    return leadFollowUps(user, leadId).stream().filter(item -> item.id().equals(followUpId)).findFirst().orElseThrow();
  }

  public List<LeadFollowUp> leadFollowUps(User user, String leadId) {
    findLead(user, leadId);
    return jdbc.query(
        """
        SELECT f.id, f.lead_id, l.company_name, f.channel, f.status, f.content, f.next_follow_up_at, f.created_at
        FROM lead_followups f
        JOIN leads l ON l.id = f.lead_id AND l.tenant_id = f.tenant_id AND l.owner_user_id = f.owner_user_id
        WHERE f.tenant_id = ? AND f.owner_user_id = ? AND f.lead_id = ?
        ORDER BY f.created_at DESC
        """,
        (rs, rowNum) -> mapFollowUp(rs),
        user.tenantId(),
        user.id(),
        leadId);
  }

  public List<LeadFollowUp> followUps(User user) {
    return jdbc.query(
        """
        SELECT f.id, f.lead_id, l.company_name, f.channel, f.status, f.content, f.next_follow_up_at, f.created_at
        FROM lead_followups f
        JOIN leads l ON l.id = f.lead_id AND l.tenant_id = f.tenant_id AND l.owner_user_id = f.owner_user_id
        WHERE f.tenant_id = ? AND f.owner_user_id = ?
        ORDER BY COALESCE(f.next_follow_up_at, f.created_at) DESC, f.created_at DESC
        LIMIT 100
        """,
        (rs, rowNum) -> mapFollowUp(rs),
        user.tenantId(),
        user.id());
  }

  private ProductProfile resolveProfile(User user, DiscoveryRequest request) {
    if (request != null && request.profileId() != null && !request.profileId().isBlank()) {
      return profiles(user).stream()
          .filter(profile -> profile.id().equals(request.profileId()))
          .findFirst()
          .orElseThrow(() -> new IllegalArgumentException("Product profile not found"));
    }
    return new ProductProfile(
        id("profile"),
        "Ad hoc profile",
        valueOrDefault(request == null ? null : request.productDescription(), ""),
        valueOrDefault(request == null ? null : request.region(), "Global"),
        request == null ? List.of() : request.buyerRoles(),
        request == null ? List.of() : request.scenarios(),
        request == null ? List.of() : request.excludedTerms());
  }

  private List<Lead> leads(User user, String runId) {
    return jdbc.query(
        """
        SELECT id, company_name, region, website, route, score, status, summary, contacts, evidence
        FROM leads
        WHERE tenant_id = ? AND owner_user_id = ? AND run_id = ?
        ORDER BY score DESC
        """,
        (rs, rowNum) -> mapLead(rs),
        user.tenantId(),
        user.id(),
        runId);
  }

  private Lead findLead(User user, String leadId) {
    return jdbc.query(
            """
            SELECT id, company_name, region, website, route, score, status, summary, contacts, evidence
            FROM leads
            WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
            """,
            (rs, rowNum) -> mapLead(rs),
            user.tenantId(),
            user.id(),
            leadId)
        .stream()
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Lead not found"));
  }

  private Lead mapLead(ResultSet rs) throws SQLException {
    return new Lead(
        rs.getString("id"),
        rs.getString("company_name"),
        rs.getString("region"),
        rs.getString("website"),
        rs.getString("route"),
        rs.getInt("score"),
        rs.getString("status"),
        rs.getString("summary"),
        split(rs.getString("contacts")),
        evidenceFromJson(rs.getString("evidence")));
  }

  private LeadFollowUp mapFollowUp(ResultSet rs) throws SQLException {
    return new LeadFollowUp(
        rs.getString("id"),
        rs.getString("lead_id"),
        rs.getString("company_name"),
        rs.getString("channel"),
        rs.getString("status"),
        rs.getString("content"),
        rs.getTimestamp("next_follow_up_at") == null ? null : rs.getTimestamp("next_follow_up_at").toLocalDateTime(),
        rs.getTimestamp("created_at").toLocalDateTime());
  }

  private byte[] leadWorkbook(DiscoveryRun run) {
    try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      var sheet = workbook.createSheet("leads");
      var header = sheet.createRow(0);
      List<String> headers = List.of("Company", "Region", "Website", "Score", "Status", "Summary");
      for (int i = 0; i < headers.size(); i++) {
        header.createCell(i).setCellValue(headers.get(i));
      }
      int rowIndex = 1;
      for (Lead lead : run.leads()) {
        var row = sheet.createRow(rowIndex++);
        row.createCell(0).setCellValue(lead.companyName());
        row.createCell(1).setCellValue(lead.region());
        row.createCell(2).setCellValue(lead.website());
        row.createCell(3).setCellValue(lead.score());
        row.createCell(4).setCellValue(lead.status());
        row.createCell(5).setCellValue(lead.summary());
      }
      workbook.write(out);
      return out.toByteArray();
    } catch (Exception exception) {
      throw new IllegalStateException("Failed to create lead export", exception);
    }
  }
}
