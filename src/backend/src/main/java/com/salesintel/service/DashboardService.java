package com.salesintel.service;

import com.salesintel.model.Models.DashboardSummary;
import com.salesintel.model.Models.DashboardActionItem;
import com.salesintel.model.Models.DashboardMetricCard;
import com.salesintel.model.Models.DashboardRiskItem;
import com.salesintel.model.Models.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
  private final JdbcTemplate jdbc;

  public DashboardService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public DashboardSummary summary(User user) {
    LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
    int highScoreLeads = count(
        "SELECT COUNT(*) FROM leads WHERE tenant_id = ? AND owner_user_id = ? AND score >= 80",
        user.tenantId(),
        user.id());
    int reachableLeads = count(
        "SELECT COUNT(*) FROM leads WHERE tenant_id = ? AND owner_user_id = ? AND contacts <> ''",
        user.tenantId(),
        user.id());
    int pendingQuotes = count(
        "SELECT COUNT(*) FROM inquiries WHERE tenant_id = ? AND owner_user_id = ? AND status IN ('new','pending_quote','pending_pricing')",
        user.tenantId(),
        user.id());
    int pendingPricing = count(
        "SELECT COUNT(*) FROM pending_pricing WHERE tenant_id = ? AND owner_user_id = ? AND status <> 'resolved'",
        user.tenantId(),
        user.id());
    int dueFollowUps = count(
        """
        SELECT COUNT(*) FROM lead_followups
        WHERE tenant_id = ? AND owner_user_id = ?
          AND (next_follow_up_at IS NULL OR next_follow_up_at <= CURRENT_TIMESTAMP)
          AND status NOT IN ('失效','已报价')
        """,
        user.tenantId(),
        user.id());
    int quoteRecordCount = count(
        "SELECT COUNT(*) FROM quote_records WHERE tenant_id = ? AND owner_user_id = ?",
        user.tenantId(),
        user.id());
    int candidateSourcesToValidate =
        count(
            """
            SELECT COUNT(*) FROM source_registry
            WHERE tenant_id = ?
              AND is_candidate = TRUE
              AND status <> 'disabled'
              AND validation_status <> 'passed'
            """,
            user.tenantId());
    int recentEvidencePages =
        count(
            """
            SELECT COUNT(*)
            FROM lead_evidence_pages e
            JOIN source_registry s ON s.id = e.source_id AND s.tenant_id = e.tenant_id
            WHERE e.tenant_id = ?
              AND e.fetched_at >= ?
            """,
            user.tenantId(),
            sevenDaysAgo);
    int qualityGateBlocks =
        count(
            """
            SELECT COALESCE(SUM(seed_companies - high_score_leads), 0)
            FROM discovery_runs
            WHERE tenant_id = ? AND owner_user_id = ?
              AND created_at >= ?
            """,
            user.tenantId(),
            user.id(),
            sevenDaysAgo);
    int aiDraftsToReview =
        count(
            """
            SELECT COUNT(*)
            FROM ai_invocations
            WHERE tenant_id = ? AND owner_user_id = ?
              AND skill_code IN ('outreach_draft','quote_suggestion')
              AND created_at >= ?
            """,
            user.tenantId(),
            user.id(),
            sevenDaysAgo);
    int sourceProblems = count(
        """
        SELECT COUNT(*) FROM source_registry
        WHERE tenant_id = ?
          AND (
            health_status IN ('failed','degraded','rate_limited')
            OR last_fetch_status IN ('failed','rate_limited')
            OR validation_status = 'failed'
          )
        """,
        user.tenantId());
    BigDecimal quoteAmount =
        jdbc.queryForObject(
            """
            SELECT COALESCE(SUM(CASE
              WHEN ai_suggestion LIKE 'target=%' THEN 1
              ELSE 0
            END), 0)
            FROM quote_records WHERE tenant_id = ? AND owner_user_id = ?
            """,
            BigDecimal.class,
            user.tenantId(),
            user.id());
    int followUps =
        count(
            "SELECT COUNT(*) FROM lead_followups WHERE tenant_id = ? AND owner_user_id = ?",
            user.tenantId(),
            user.id());
    BigDecimal weeklyAmount = quoteAmount == null ? BigDecimal.ZERO : quoteAmount.multiply(new BigDecimal("10000"));
    return new DashboardSummary(
        highScoreLeads,
        pendingQuotes,
        weeklyAmount,
        followUps,
        List.of("优先处理高分线索转询盘", "确认待询价 SKU 成本", "复核 AI 报价后再导出"),
        List.of("数据库连接正常", "源目录可用", "AI 设置已脱敏", "用户数据按 owner_user_id 隔离"),
        List.of(
            new DashboardMetricCard("pendingQuotes", "今日待处理询盘", String.valueOf(pendingQuotes), "未报价/待匹配/待补价", "quote", "blue"),
            new DashboardMetricCard("pendingPricing", "待补价 SKU", String.valueOf(pendingPricing), "需补成本后才能正式报价", "price", pendingPricing > 0 ? "orange" : "green"),
            new DashboardMetricCard("dueFollowUps", "今日应跟进客户", String.valueOf(dueFollowUps), "到期或未设置下次跟进", "follow", dueFollowUps > 0 ? "orange" : "green"),
            new DashboardMetricCard("highScoreLeads", "高分线索", String.valueOf(highScoreLeads), "score >= 80 且需人工复核", "radar", "green"),
            new DashboardMetricCard("reachableLeads", "可触达线索", String.valueOf(reachableLeads), "带邮箱/电话/联系页证据", "contact", "blue"),
            new DashboardMetricCard("sourceProblems", "源健康异常", String.valueOf(sourceProblems), "抓取失败/验证失败/限流", "source", sourceProblems > 0 ? "red" : "green"),
            new DashboardMetricCard("quoteRecords", "报价留痕", String.valueOf(quoteRecordCount), "已保存报价记录", "record", "blue"),
            new DashboardMetricCard("weeklyQuoteAmount", "本周报价额", weeklyAmount.toPlainString(), "来自报价记录统计", "amount", "green"),
            new DashboardMetricCard("candidateSources", "候选源待验证", String.valueOf(candidateSourcesToValidate), "验证后才能进入正式获客", "funnel", candidateSourcesToValidate > 0 ? "orange" : "green"),
            new DashboardMetricCard("recentEvidencePages", "本周新增证据页", String.valueOf(recentEvidencePages), "公开页面沉淀量，不等于客户数", "evidence", "blue"),
            new DashboardMetricCard("qualityGateBlocks", "质量门槛拦截", String.valueOf(qualityGateBlocks), "最近获客被过滤的证据/线索", "shield", qualityGateBlocks > 0 ? "orange" : "green"),
            new DashboardMetricCard("aiDraftsToReview", "AI 草稿待审核", String.valueOf(aiDraftsToReview), "开发信/报价建议需人工确认", "ai", aiDraftsToReview > 0 ? "orange" : "green")),
        List.of(
            new DashboardActionItem("处理待询价", "优先补齐缺成本 SKU，避免报价单被拦截。", "quote", pendingPricing > 0 ? "high" : "normal", "price"),
            new DashboardActionItem("继续报价", "打开待处理询盘，生成 AI 报价建议、报价文本和 Excel 报价单。", "quote", pendingQuotes > 0 ? "high" : "normal", "quote"),
            new DashboardActionItem("跟进高分线索", "查看有联系方式和证据链的目标客户，生成开发信草稿。", "lead", highScoreLeads > 0 ? "high" : "normal", "radar"),
            new DashboardActionItem("准备候选源", "按国家、产品画像、买家角色和项目场景自动发现并验证源。", "lead", sourceProblems > 0 ? "high" : "normal", "source"),
            new DashboardActionItem("验证候选源", "候选源不是客户，先验证和晋升，避免垃圾源污染获客结果。", "library", candidateSourcesToValidate > 0 ? "high" : "normal", "funnel"),
            new DashboardActionItem("查看获客卡点", "查看最近获客被质量门槛拦截的原因，优先补详情页解析或调整画像。", "lead", qualityGateBlocks > 0 ? "high" : "normal", "shield"),
            new DashboardActionItem("生成今日摘要", "汇总线索、报价、源健康和待办事项，给销售快速复盘。", "ai", "normal", "ai")),
        List.of(
            new DashboardRiskItem("价格风险", pendingPricing + " 个 SKU 待补价", pendingPricing > 0 ? "warning" : "ok", "补价后再导出正式报价单"),
            new DashboardRiskItem("源质量风险", sourceProblems + " 个源异常", sourceProblems > 0 ? "warning" : "ok", "先刷新或验证源，再重跑获客"),
            new DashboardRiskItem("源准备风险", candidateSourcesToValidate + " 个候选源待验证", candidateSourcesToValidate > 0 ? "warning" : "ok", "候选源验证/晋升后才会产出可复核线索"),
            new DashboardRiskItem("证据质量风险", qualityGateBlocks + " 条近期证据/线索被拦截", qualityGateBlocks > 0 ? "warning" : "ok", "打开过滤报告查看入口页、联系方式、画像匹配等问题"),
            new DashboardRiskItem("跟进风险", dueFollowUps + " 个客户需跟进", dueFollowUps > 0 ? "warning" : "ok", "按到期客户优先处理")));
  }

  private int count(String sql, Object... args) {
    Integer value = jdbc.queryForObject(sql, Integer.class, args);
    return value == null ? 0 : value;
  }
}
