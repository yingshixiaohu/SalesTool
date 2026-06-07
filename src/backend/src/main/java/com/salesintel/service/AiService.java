package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;

import com.salesintel.model.Models.AiInvocation;
import com.salesintel.model.Models.AiSettings;
import com.salesintel.model.Models.AiSkill;
import com.salesintel.model.Models.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AiService {
  private final JdbcTemplate jdbc;
  private final AiProviderClient aiProviderClient;

  public AiService(JdbcTemplate jdbc, AiProviderClient aiProviderClient) {
    this.jdbc = jdbc;
    this.aiProviderClient = aiProviderClient;
  }

  public List<AiSkill> skills() {
    return List.of(
        new AiSkill("quote_suggestion", "报价建议", "生成保守价、目标价、冲单价和风险说明", "ready"),
        new AiSkill("sales_report", "销售报表", "生成线索质量、报价转化和利润摘要", "ready"),
        new AiSkill("lead_explanation", "线索解释", "解释公司为什么像目标客户，以及证据链是否可信", "ready"),
        new AiSkill("outreach_draft", "开发信草稿", "生成邮件或即时通讯首触达草稿", "ready"),
        new AiSkill("source_diagnosis", "源质量诊断", "分析源覆盖、噪声、更新周期和候选源价值", "beta"),
        new AiSkill("knowledge_qa", "知识库问答", "基于产品库、报价规则和销售记录回答问题", "ready"));
  }

  public Map<String, Object> runSkill(User user, String skillCode, Map<String, Object> request) {
    AiSettings settings = rawAiSettings(user);
    String inputSnapshot = request.toString();
    String errorMessage = "";
    String executionMode = "RULE_LOCAL";
    int latencyMs = 0;
    int tokenUsage = 520;
    String result;

    if (canCallProvider(settings)) {
      try {
        AiProviderClient.ProviderResult providerResult =
            aiProviderClient.complete(settings, skillCode, inputSnapshot);
        result = providerResult.content();
        tokenUsage = providerResult.tokenUsage();
        latencyMs = providerResult.latencyMs();
        executionMode = "LIVE_AI_PROVIDER";
      } catch (IllegalStateException exception) {
        errorMessage = truncate(exception.getMessage(), 1000);
        result = localResult(skillCode, request);
      }
    } else {
      result = localResult(skillCode, request);
    }

    String invocationId =
        recordInvocation(
            user,
            skillCode,
            String.valueOf(request.getOrDefault("relatedId", "")),
            inputSnapshot,
            result,
            tokenUsage,
            settings.model(),
            executionMode,
            latencyMs,
            errorMessage);
    return Map.of(
        "invocationId",
        invocationId,
        "status",
        "completed",
        "executionMode",
        executionMode,
        "latencyMs",
        latencyMs,
        "errorMessage",
        errorMessage,
        "result",
        Map.of("message", result));
  }

  public String recordInvocation(
      User user, String skillCode, String relatedId, String inputSnapshot, String outputSnapshot, int tokenUsage) {
    return recordInvocation(
        user,
        skillCode,
        relatedId,
        inputSnapshot,
        outputSnapshot,
        tokenUsage,
        rawAiSettings(user).model(),
        "RULE_LOCAL",
        0,
        "");
  }

  private String recordInvocation(
      User user,
      String skillCode,
      String relatedId,
      String inputSnapshot,
      String outputSnapshot,
      int tokenUsage,
      String model,
      String executionMode,
      int latencyMs,
      String errorMessage) {
    String invocationId = id("ai");
    jdbc.update(
        """
        INSERT INTO ai_invocations (id, tenant_id, owner_user_id, skill_code, related_id, model, input_snapshot,
                                    output_snapshot, token_usage, execution_mode, latency_ms, error_message)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        invocationId,
        user.tenantId(),
        user.id(),
        skillCode,
        relatedId == null ? "" : relatedId,
        model,
        inputSnapshot,
        outputSnapshot,
        tokenUsage,
        executionMode,
        latencyMs,
        errorMessage == null ? "" : errorMessage);
    return invocationId;
  }

  public List<AiInvocation> invocations(User user) {
    return jdbc.query(
        """
        SELECT id, skill_code, related_id, model, input_snapshot, output_snapshot, token_usage,
               execution_mode, latency_ms, error_message, created_at
        FROM ai_invocations
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) ->
            new AiInvocation(
                rs.getString("id"),
                rs.getString("skill_code"),
                rs.getString("related_id"),
                rs.getString("model"),
                rs.getString("input_snapshot"),
                rs.getString("output_snapshot"),
                rs.getInt("token_usage"),
                rs.getString("execution_mode"),
                rs.getInt("latency_ms"),
                rs.getString("error_message"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        user.tenantId(),
        user.id());
  }

  public Map<String, Object> report(User user) {
    int leads =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM leads WHERE tenant_id = ? AND owner_user_id = ? AND score >= 80",
            Integer.class,
            user.tenantId(),
            user.id());
    int quotes =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM quote_records WHERE tenant_id = ? AND owner_user_id = ?",
            Integer.class,
            user.tenantId(),
            user.id());
    recordInvocation(user, "sales_report", "dashboard", "lead=" + leads + ", quote=" + quotes, "report generated", 430);
    return Map.of(
        "title",
        "销售智能周报",
        "generatedAt",
        LocalDateTime.now().toString(),
        "summary",
        "高分线索 " + leads + " 条，已保存报价 " + quotes + " 条。建议优先处理待询价产品和高分项目承包商。",
        "leadQuality",
        leads,
        "quoteRecords",
        quotes);
  }

  private AiSettings rawAiSettings(User user) {
    return jdbc.query(
            """
            SELECT enabled, provider, base_url, model, api_key_encrypted, timeout_seconds,
                   max_tokens, temperature, monthly_budget
            FROM ai_settings
            WHERE user_id = ?
            """,
            (rs, rowNum) ->
                new AiSettings(
                    rs.getBoolean("enabled"),
                    rs.getString("provider"),
                    rs.getString("base_url"),
                    rs.getString("model"),
                    rs.getString("api_key_encrypted"),
                    rs.getInt("timeout_seconds"),
                    rs.getInt("max_tokens"),
                    rs.getBigDecimal("temperature"),
                    rs.getBigDecimal("monthly_budget")),
            user.id())
        .stream()
        .findFirst()
        .orElse(
            new AiSettings(
                false,
                "openai",
                "https://api.openai.com/v1",
                "gpt-4.1-mini",
                "",
                60,
                4000,
                new BigDecimal("0.30"),
                new BigDecimal("50")));
  }

  private static boolean canCallProvider(AiSettings settings) {
    String key = settings.apiKey() == null ? "" : settings.apiKey();
    return settings.enabled()
        && settings.baseUrl() != null
        && !settings.baseUrl().isBlank()
        && !key.isBlank()
        && !key.contains("****");
  }

  private static String localResult(String skillCode, Map<String, Object> request) {
    return switch (skillCode) {
      case "sales_report" -> "本周高分线索集中在项目承包商和系统集成商，报价转化关键卡点是待询价 SKU。";
      case "lead_explanation" ->
          "该线索被判定为目标客户，是因为 "
              + value(request, "company", "该公司")
              + " 的公开证据显示其与 "
              + value(request, "evidenceSummary", "公司类型、项目场景和公开联系方式")
              + " 匹配；事实仍需人工复核。";
      case "quote_suggestion" -> quoteSuggestionDraft(request);
      case "outreach_draft" -> outreachDraft(request);
      case "source_diagnosis" -> "当前源覆盖稳定，但候选源需要连续两次健康检查和联系方式命中率验证后再晋升。";
      case "knowledge_qa" -> "产品库、报价规则和历史记录已纳入回答范围；涉及最终价格仍需人工确认。";
      default -> "AI skill completed with manual-review boundary.";
    };
  }

  private static String quoteSuggestionDraft(Map<String, Object> request) {
    String customer = value(request, "customer", "当前客户");
    String country = value(request, "country", "目标国家/地区");
    String product = value(request, "product", "客户询盘产品");
    String inquirySummary = value(request, "inquirySummary", "客户询盘明细");
    return """
        报价建议（规则本地模式，需人工复核）

        客户：%s
        国家/地区：%s
        产品范围：%s
        询盘摘要：%s

        建议报价带：
        - 保守价：在当前成本和运费未完全确认前，优先保护毛利，适合交期紧、型号价格波动大或客户议价能力强的场景。
        - 目标价：以产品库成本、默认利润率和实时汇率为基准，作为首轮正式报价的推荐中位价。
        - 冲单价：只用于明确有复购潜力、可接受替代型号或能够锁定批量订单的客户，必须再次确认库存、账期、运费和汇率。

        人工复核清单：核对 SKU、数量、成本有效期、供应商来源、交期、汇率、付款条款和最终报价单模板；AI 只辅助整理和提示风险，不能替代最终报价确认。
        """
        .formatted(customer, country, product, inquirySummary);
  }

  private static String outreachDraft(Map<String, Object> request) {
    String company = value(request, "company", "your team");
    String product = value(request, "product", "the requested products");
    String evidence = value(request, "evidenceSummary", "your public project and sourcing scope may match our supply capability");
    return """
        Hello %s team,

        We noticed from public evidence that %s. We may be able to support your %s sourcing with reviewed quotation options, availability checks and flexible delivery planning.

        If you are evaluating suppliers, could you share the target models, quantities and delivery country? We can prepare a concise quote for your manual review.

        This is an AI-assisted draft for manual review only. Please verify the customer facts and final offer before sending.
        """
        .formatted(company, evidence, product);
  }

  private static String value(Map<String, Object> request, String key, String fallback) {
    Object value = request == null ? null : request.get(key);
    if (value == null || value.toString().isBlank()) {
      return fallback;
    }
    return truncate(value.toString(), 500);
  }

  private static String truncate(String value, int maxLength) {
    if (value == null) {
      return "";
    }
    return value.length() <= maxLength ? value : value.substring(0, maxLength);
  }
}
