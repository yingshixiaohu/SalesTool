package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.join;
import static com.salesintel.service.DataSupport.split;
import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.ContactVerification;
import java.net.InetAddress;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.naming.directory.InitialDirContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ContactVerificationService {
  private static final Pattern EMAIL_PATTERN =
      Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$", Pattern.CASE_INSENSITIVE);
  private static final Pattern PHONE_PATTERN =
      Pattern.compile("^\\+?\\d[\\d\\s().-]{6,}\\d$");

  private final JdbcTemplate jdbc;

  public ContactVerificationService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public ContactVerification verifyAndSave(
      String tenantId, String sourceId, String evidencePageId, String contactSource) {
    ContactVerification verification = verify(contactSource);
    int updated =
        jdbc.update(
            """
            UPDATE lead_contact_verifications
            SET contact_value = ?, contact_type = ?, status = ?, score = ?, risk_labels = ?,
                explanation = ?, verified_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND evidence_page_id = ?
            """,
            verification.contactValue(),
            verification.contactType(),
            verification.status(),
            verification.score(),
            join(verification.riskLabels()),
            verification.explanation(),
            tenantId,
            evidencePageId);
    if (updated == 0) {
      jdbc.update(
          """
          INSERT INTO lead_contact_verifications
            (id, tenant_id, source_id, evidence_page_id, contact_value, contact_type, status, score, risk_labels, explanation)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          """,
          id("cv"),
          tenantId,
          sourceId,
          evidencePageId,
          verification.contactValue(),
          verification.contactType(),
          verification.status(),
          verification.score(),
          join(verification.riskLabels()),
          verification.explanation());
    }
    return verification;
  }

  public ContactVerification verificationForEvidence(
      String tenantId, String sourceId, String evidencePageId, String contactSource) {
    return jdbc
        .query(
            """
            SELECT contact_value, contact_type, status, score, risk_labels, explanation, verified_at
            FROM lead_contact_verifications
            WHERE tenant_id = ? AND evidence_page_id = ?
            """,
            (rs, rowNum) ->
                new ContactVerification(
                    rs.getString("contact_value"),
                    rs.getString("contact_type"),
                    rs.getString("status"),
                    rs.getInt("score"),
                    split(rs.getString("risk_labels")),
                    rs.getString("explanation"),
                    rs.getTimestamp("verified_at").toLocalDateTime()),
            tenantId,
            evidencePageId)
        .stream()
        .findFirst()
        .orElseGet(() -> verifyAndSave(tenantId, sourceId, evidencePageId, contactSource));
  }

  public ContactVerification verify(String contactSource) {
    String contact = valueOrDefault(contactSource, "").trim();
    if (contact.isBlank() || "public_page_visible_text".equalsIgnoreCase(contact)) {
      return new ContactVerification(
          "",
          "none",
          "NO_DIRECT_CONTACT",
          20,
          List.of("NO_DIRECT_CONTACT"),
          "公开页面未发现可直接触达的邮箱或电话，只能作为低可信线索人工复核。",
          LocalDateTime.now());
    }

    String normalized = contact.toLowerCase(Locale.ROOT);
    if (EMAIL_PATTERN.matcher(normalized).matches()) {
      return verifyEmail(contact, normalized);
    }
    if (PHONE_PATTERN.matcher(contact).matches()) {
      return new ContactVerification(
          contact,
          "phone",
          "VERIFIED_PATTERN",
          62,
          List.of("PHONE_FORMAT_VALID", "REQUIRES_MANUAL_REACHABILITY_CHECK"),
          "电话号码格式看起来有效，但系统未做平台或运营商可达性探测，联系前需人工复核。",
          LocalDateTime.now());
    }
    return new ContactVerification(
        contact,
        "unknown",
        "INVALID_OR_PLACEHOLDER",
        8,
        List.of("INVALID_FORMAT"),
        "联系方式格式无法识别，不能作为可直接触达客户使用。",
        LocalDateTime.now());
  }

  public int scoreDelta(ContactVerification verification) {
    if (verification == null) {
      return -10;
    }
    return switch (verification.status()) {
      case "VERIFIED_PATTERN" -> verification.score() >= 85 ? 18 : 10;
      case "LOW_CONFIDENCE" -> -6;
      case "NO_DIRECT_CONTACT" -> -14;
      case "INVALID_OR_PLACEHOLDER" -> -40;
      default -> -10;
    };
  }

  private ContactVerification verifyEmail(String contact, String normalized) {
    List<String> labels = new ArrayList<>();
    String domain = normalized.substring(normalized.indexOf('@') + 1);
    String local = normalized.substring(0, normalized.indexOf('@'));
    int score = 76;

    if (isPlaceholderDomain(domain)) {
      return new ContactVerification(
          contact,
          "email",
          "INVALID_OR_PLACEHOLDER",
          5,
          List.of("PLACEHOLDER_DOMAIN"),
          "邮箱域名属于 example/test/invalid 等占位或测试域名，不能作为真实联系方式。",
          LocalDateTime.now());
    }

    if (isNoReplyRole(local)) {
      labels.add("NO_REPLY_OR_BOUNCE_ROLE");
      score -= 70;
    }

    if (isBlacklistedRole(local)) {
      labels.add("BLACKLISTED_ROLE_EMAIL");
      score -= 70;
    }

    if (isDisposableEmailDomain(domain)) {
      labels.add("DISPOSABLE_EMAIL_DOMAIN");
      score -= 70;
    }

    if (isFreeMailDomain(domain)) {
      labels.add("FREE_MAIL_DOMAIN");
      score -= 42;
    }

    if (isProcurementRole(local)) {
      score += 22;
      labels.add("PROCUREMENT_ROLE_EMAIL");
    } else if (isGenericRole(local)) {
      score -= 10;
      labels.add("GENERIC_ROLE_EMAIL");
    } else {
      labels.add("NAMED_OR_DEPARTMENT_EMAIL");
    }

    if (hasResolvableMailDomain(domain)) {
      score += 8;
      labels.add("DOMAIN_RESOLVES");
    } else {
      score -= 14;
      labels.add("MX_UNKNOWN");
    }

    score = Math.max(0, Math.min(score, 100));
    String status =
        score >= 60
                && !labels.contains("NO_REPLY_OR_BOUNCE_ROLE")
                && !labels.contains("BLACKLISTED_ROLE_EMAIL")
                && !labels.contains("DISPOSABLE_EMAIL_DOMAIN")
            ? "VERIFIED_PATTERN"
            : "LOW_CONFIDENCE";
    String explanation =
        status.equals("VERIFIED_PATTERN")
            ? "邮箱格式有效，域名和角色特征具备较高可信度；仍需人工确认是否属于目标采购联系人。"
            : "邮箱格式有效但域名或角色特征可信度不足，建议作为低优先级线索人工复核。";
    return new ContactVerification(contact, "email", status, score, labels, explanation, LocalDateTime.now());
  }

  private boolean hasResolvableMailDomain(String domain) {
    if (domain.endsWith(".local")) {
      return false;
    }
    try {
      new InitialDirContext().getAttributes("dns:/" + domain, new String[] {"MX"});
      return true;
    } catch (Exception ignored) {
      try {
        InetAddress.getByName(domain);
        return true;
      } catch (Exception exception) {
        return false;
      }
    }
  }

  private boolean isPlaceholderDomain(String domain) {
    return domain.contains("example.com")
        || domain.endsWith(".example")
        || domain.endsWith(".test")
        || domain.endsWith(".invalid");
  }

  private boolean isFreeMailDomain(String domain) {
    return List.of(
            "gmail.com",
            "googlemail.com",
            "yahoo.com",
            "hotmail.com",
            "outlook.com",
            "live.com",
            "aol.com",
            "icloud.com",
            "proton.me",
            "protonmail.com",
            "mail.com",
            "qq.com",
            "163.com",
            "126.com")
        .contains(domain);
  }

  private boolean isDisposableEmailDomain(String domain) {
    return List.of(
            "mailinator.com",
            "10minutemail.com",
            "guerrillamail.com",
            "yopmail.com",
            "tempmail.com",
            "temp-mail.org",
            "sharklasers.com",
            "throwawaymail.com",
            "getnada.com",
            "trashmail.com")
        .contains(domain);
  }

  private boolean isNoReplyRole(String local) {
    return containsAny(local, "noreply", "no-reply", "donotreply", "do-not-reply", "bounce", "mailer-daemon");
  }

  private boolean isBlacklistedRole(String local) {
    return containsAny(
        local,
        "abuse",
        "postmaster",
        "webmaster",
        "privacy",
        "gdpr",
        "dpo",
        "unsubscribe",
        "spam",
        "security-alert");
  }

  private boolean isProcurementRole(String local) {
    return containsAny(local, "procurement", "purchase", "purchasing", "sourcing", "rfq", "tender", "buyer");
  }

  private boolean isGenericRole(String local) {
    return containsAny(local, "info", "sales", "hello", "contact", "admin", "support", "marketing");
  }

  private boolean containsAny(String text, String... needles) {
    for (String needle : needles) {
      if (text.contains(needle)) {
        return true;
      }
    }
    return false;
  }
}
