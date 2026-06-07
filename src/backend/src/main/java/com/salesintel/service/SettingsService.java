package com.salesintel.service;

import com.salesintel.model.Models.AiSettings;
import com.salesintel.model.Models.PersonalSettings;
import com.salesintel.model.Models.User;
import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class SettingsService {
  private final JdbcTemplate jdbc;
  private final AuthService authService;

  public SettingsService(JdbcTemplate jdbc, AuthService authService) {
    this.jdbc = jdbc;
    this.authService = authService;
  }

  public PersonalSettings personalSettings(User user) {
    return jdbc.query(
            """
            SELECT language, timezone, currency, quote_template, follow_up_days
            FROM personal_settings WHERE user_id = ?
            """,
            (rs, rowNum) ->
                new PersonalSettings(
                    rs.getString("language"),
                    rs.getString("timezone"),
                    rs.getString("currency"),
                    rs.getString("quote_template"),
                    rs.getInt("follow_up_days")),
            user.id())
        .stream()
        .findFirst()
        .orElse(new PersonalSettings("zh-CN", "Asia/Shanghai", "USD", "standard_export", 3));
  }

  public PersonalSettings savePersonalSettings(User user, PersonalSettings settings) {
    int updated = jdbc.update(
        """
        UPDATE personal_settings
        SET language = ?, timezone = ?, currency = ?, quote_template = ?, follow_up_days = ?, updated_at = CURRENT_TIMESTAMP
        WHERE user_id = ?
        """,
        settings.language(),
        settings.timezone(),
        settings.currency(),
        settings.quoteTemplate(),
        settings.followUpDays(),
        user.id());
    if (updated == 0) {
      jdbc.update(
          """
          INSERT INTO personal_settings (user_id, language, timezone, currency, quote_template, follow_up_days)
          VALUES (?, ?, ?, ?, ?, ?)
          """,
          user.id(),
          settings.language(),
          settings.timezone(),
          settings.currency(),
          settings.quoteTemplate(),
          settings.followUpDays());
    }
    authService.audit(user, "personal_settings_update", user.username(), "Updated personal settings");
    return personalSettings(user);
  }

  public AiSettings aiSettings(User user) {
    return jdbc.query(
            """
            SELECT enabled, provider, base_url, model, api_key_encrypted, timeout_seconds, max_tokens, temperature, monthly_budget
            FROM ai_settings WHERE user_id = ?
            """,
            (rs, rowNum) ->
                new AiSettings(
                    rs.getBoolean("enabled"),
                    rs.getString("provider"),
                    rs.getString("base_url"),
                    rs.getString("model"),
                    maskKey(rs.getString("api_key_encrypted")),
                    rs.getInt("timeout_seconds"),
                    rs.getInt("max_tokens"),
                    rs.getBigDecimal("temperature"),
                    rs.getBigDecimal("monthly_budget")),
            user.id())
        .stream()
        .findFirst()
        .orElse(
            new AiSettings(
                true,
                "openai",
                "https://api.openai.com/v1",
                "gpt-4.1-mini",
                "sk-****demo",
                60,
                4000,
                new BigDecimal("0.30"),
                new BigDecimal("50")));
  }

  public AiSettings saveAiSettings(User user, AiSettings settings) {
    String storedKey = resolveStoredKey(user, settings.apiKey());
    int updated = jdbc.update(
        """
        UPDATE ai_settings
        SET enabled = ?, provider = ?, base_url = ?, model = ?, api_key_encrypted = ?,
            timeout_seconds = ?, max_tokens = ?, temperature = ?, monthly_budget = ?, updated_at = CURRENT_TIMESTAMP
        WHERE user_id = ?
        """,
        settings.enabled(),
        settings.provider(),
        settings.baseUrl(),
        settings.model(),
        storedKey,
        settings.timeoutSeconds(),
        settings.maxTokens(),
        settings.temperature(),
        settings.monthlyBudget(),
        user.id());
    if (updated == 0) {
      jdbc.update(
          """
          INSERT INTO ai_settings (user_id, enabled, provider, base_url, model, api_key_encrypted,
                                   timeout_seconds, max_tokens, temperature, monthly_budget)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          """,
          user.id(),
          settings.enabled(),
          settings.provider(),
          settings.baseUrl(),
          settings.model(),
          storedKey,
          settings.timeoutSeconds(),
          settings.maxTokens(),
          settings.temperature(),
          settings.monthlyBudget());
    }
    authService.audit(user, "ai_settings_update", settings.provider() + "/" + settings.model(), "Updated AI model settings");
    return aiSettings(user);
  }

  private String resolveStoredKey(User user, String incoming) {
    if (incoming == null || incoming.isBlank() || incoming.contains("****")) {
      return jdbc.queryForList(
              "SELECT api_key_encrypted FROM ai_settings WHERE user_id = ?",
              String.class,
              user.id())
          .stream()
          .findFirst()
          .orElse("sk-****demo");
    }
    return incoming;
  }

  private static String maskKey(String apiKey) {
    if (apiKey == null || apiKey.isBlank()) {
      return "";
    }
    if (apiKey.contains("****")) {
      return apiKey;
    }
    String suffix = apiKey.length() > 4 ? apiKey.substring(apiKey.length() - 4) : apiKey;
    String prefix = apiKey.startsWith("sk-") ? "sk-" : "";
    return prefix + "****" + suffix;
  }
}
