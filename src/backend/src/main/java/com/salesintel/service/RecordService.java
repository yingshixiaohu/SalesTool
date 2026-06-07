package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;

import com.salesintel.model.Models.AuditLog;
import com.salesintel.model.Models.OutreachRecord;
import com.salesintel.model.Models.SavedRecord;
import com.salesintel.model.Models.User;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RecordService {
  private final JdbcTemplate jdbc;
  private final AuthService authService;

  public RecordService(JdbcTemplate jdbc, AuthService authService) {
    this.jdbc = jdbc;
    this.authService = authService;
  }

  public SavedRecord saveOutreach(User user, OutreachRecord input) {
    String recordId = id("or");
    jdbc.update(
        """
        INSERT INTO outreach_records (id, tenant_id, owner_user_id, lead_id, contact, draft_content)
        VALUES (?, ?, ?, ?, ?, ?)
        """,
        recordId,
        user.tenantId(),
        user.id(),
        input.leadId(),
        input.contact(),
        input.draftContent());
    authService.audit(user, "outreach_record_save", input.leadId(), "Saved outreach draft");
    return new SavedRecord(recordId);
  }

  public List<OutreachRecord> outreachRecords(User user) {
    return jdbc.query(
        """
        SELECT id, lead_id, contact, draft_content, created_at
        FROM outreach_records
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) ->
            new OutreachRecord(
                rs.getString("id"),
                rs.getString("lead_id"),
                rs.getString("contact"),
                rs.getString("draft_content"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        user.tenantId(),
        user.id());
  }

  public List<AuditLog> auditLogs(User user) {
    return jdbc.query(
        """
        SELECT id, actor_user_id, action, target, detail, created_at
        FROM audit_logs
        WHERE tenant_id = ?
        ORDER BY created_at DESC
        LIMIT 100
        """,
        (rs, rowNum) ->
            new AuditLog(
                rs.getString("id"),
                rs.getString("actor_user_id"),
                rs.getString("action"),
                rs.getString("target"),
                rs.getString("detail"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        user.tenantId());
  }
}
