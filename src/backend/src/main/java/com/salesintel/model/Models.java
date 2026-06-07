package com.salesintel.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Models {
  private Models() {}

  public record User(
      String id, String tenantId, String name, String username, List<String> roles, boolean forcePasswordChange) {
    public User(String id, String tenantId, String name, String username, List<String> roles) {
      this(id, tenantId, name, username, roles, false);
    }
  }

  public record LoginRequest(String username, String password) {}

  public record LoginResponse(String token, User user) {}

  public record ChangePasswordRequest(String oldPassword, String newPassword) {}

  public record ResetPasswordRequest(String newPassword) {}

  public record PersonalSettings(
      String language, String timezone, String currency, String quoteTemplate, int followUpDays) {}

  public record AiSettings(
      boolean enabled,
      String provider,
      String baseUrl,
      String model,
      String apiKey,
      int timeoutSeconds,
      int maxTokens,
      BigDecimal temperature,
      BigDecimal monthlyBudget) {}

  public record AiSkill(String code, String name, String description, String status) {}

  public record AiInvocation(
      String id,
      String skillCode,
      String relatedId,
      String model,
      String inputSnapshot,
      String outputSnapshot,
      int tokenUsage,
      String executionMode,
      int latencyMs,
      String errorMessage,
      LocalDateTime createdAt) {}

  public record Evidence(String label, String text) {}

  public record Lead(
      String id,
      String companyName,
      String region,
      String website,
      String route,
      int score,
      String status,
      String summary,
      List<String> contacts,
      List<Evidence> evidence) {}

  public record LeadReviewUpdate(String status) {}

  public record LeadFeedbackRequest(String feedbackType, String note) {}

  public record LeadFeedback(
      String id,
      String leadId,
      String evidenceUrl,
      String feedbackType,
      String note,
      LocalDateTime createdAt) {}

  public record LeadFollowUpRequest(
      String channel, String status, String content, String nextFollowUpAt) {}

  public record LeadFollowUp(
      String id,
      String leadId,
      String companyName,
      String channel,
      String status,
      String content,
      LocalDateTime nextFollowUpAt,
      LocalDateTime createdAt) {}

  public record SourcePlanItem(
      String sourceId,
      String name,
      String sourceType,
      String url,
      String status,
      String reason,
      String dataMode,
      String dataModeNote,
      int evidencePages,
      String lastFetchStatus,
      String lastFetchError,
      String diagnosticNote,
      String nextAction) {}

  public record DiscoveryStats(
      int seedCompanies, int highScoreLeads, int reachableLeads, int convertibleLeads) {}

  public record EvidenceFilterReason(
      String code, String labelZh, int count, String explanation, String suggestedAction) {}

  public record EvidenceFilterSample(
      String evidenceId,
      String sourceId,
      String sourceName,
      String url,
      String pageTitle,
      String reasonCode,
      String reasonLabelZh,
      int score,
      String suggestedAction) {}

  public record EvidenceFilterReport(
      int evidencePages,
      int acceptedLeads,
      int rejectedEvidencePages,
      List<EvidenceFilterReason> reasons,
      List<EvidenceFilterSample> samples) {}

  public record DiscoveryRun(
      String runId,
      String status,
      String dataMode,
      String dataModeNote,
      DiscoveryStats stats,
      SourceReadinessSummary sourceReadiness,
      EvidenceFilterReport filterReport,
      List<SourcePlanItem> sourcePlan,
      List<Lead> leads) {}

  public record SourceReadinessSummary(
      int selectedSources,
      int formalSources,
      int candidateSources,
      int verifiedSources,
      int sourcesWithEvidence,
      int placeholderSources,
      int searchPlanSources,
      String stage,
      String blockerZh,
      String nextActionZh) {}

  public record DiscoveryRequest(
      String profileId,
      String productDescription,
      String region,
      List<String> buyerRoles,
      List<String> scenarios,
      List<String> excludedTerms,
      int searchDepth) {}

  public record DiscoveryResponse(String runId, String status) {}

  public record ProductProfile(
      String id,
      String name,
      String productDescription,
      String region,
      List<String> buyerRoles,
      List<String> scenarios,
      List<String> excludedTerms) {}

  public record LeadProfileTerm(
      String id,
      String type,
      String labelZh,
      List<String> aliasesEn,
      List<String> normalizedTerms,
      String alignmentStatus,
      boolean builtin,
      int usageCount) {}

  public record LeadProfileDictionaries(
      List<LeadProfileTerm> buyerRoles,
      List<LeadProfileTerm> projectScenarios,
      List<LeadProfileTerm> excludedTerms) {}

  public record ProductTerm(
      String id,
      String labelZh,
      List<String> aliasesEn,
      List<String> normalizedTerms,
      List<String> recommendedSourceTypes,
      List<String> defaultBuyerRoles,
      List<String> defaultProjectScenarios,
      List<String> defaultExcludedTerms,
      String alignmentStatus,
      boolean builtin,
      int usageCount,
      int candidateSourceCount,
      int formalSourceCount,
      int acceptedLeadCount) {}

  public record ProductDictionaries(List<ProductTerm> productTerms) {}

  public record ProductTermRequest(
      String labelZh,
      List<String> aliasesEn,
      List<String> normalizedTerms,
      List<String> recommendedSourceTypes,
      List<String> defaultBuyerRoles,
      List<String> defaultProjectScenarios,
      List<String> defaultExcludedTerms) {}

  public record Product(
      String id,
      String sku,
      String name,
      String brand,
      String category,
      BigDecimal costUsd,
      String currency,
      LocalDateTime updatedAt) {}

  public record CatalogImportChange(
      String sku,
      String changeType,
      String oldCostUsd,
      String newCostUsd,
      String oldCurrency,
      String newCurrency,
      String note) {}

  public record CatalogImportResult(
      String versionId,
      int imported,
      int created,
      int updated,
      int unchanged,
      int conflicts,
      List<CatalogImportChange> changes) {
    public CatalogImportResult(String versionId, int imported) {
      this(versionId, imported, imported, 0, 0, 0, List.of());
    }
  }

  public record SourceItem(
      String id,
      String name,
      String sourceType,
      String url,
      List<String> countries,
      List<String> productTags,
      List<String> buyerRoles,
      List<String> scenarios,
      String status,
      String healthStatus,
      String refreshPolicy,
      String refreshTimezone,
      String refreshCycle,
      LocalDateTime lastRefreshedAt,
      LocalDateTime nextRefreshAt,
      String lastFetchStatus,
      String lastFetchError,
      String lastFetchJobId,
      int lastFetchEvidenceCount,
      String countryFocus,
      String productCategory,
      String buyerRoleFocus,
      String projectScenario,
      String discoveryQuery,
      int discoveryConfidence,
      String discoveryReason,
      LocalDateTime discoveredAt,
      String reviewedByUserId,
      LocalDateTime reviewedAt,
      String validationStatus,
      int validationScore,
      String validationFailureCategory,
      String validationPageType,
      String validationMessage,
      String validationRecommendation,
      int validationEvidenceCount,
      LocalDateTime validatedAt,
      int qualityScore,
      boolean candidate,
      String dataMode,
      String dataModeNote,
      String channelLabelZh,
      List<String> targetCustomerLabelsZh,
      List<String> industryLabelsZh,
      String sourceDescriptionZh) {}

  public record SourceUpsertRequest(
      String name,
      String sourceType,
      String url,
      List<String> countries,
      List<String> productTags,
      List<String> buyerRoles,
      List<String> scenarios,
      String refreshCycle,
      String refreshTimezone,
      Integer qualityScore) {}

  public record SourceLibrary(List<SourceItem> formal, List<SourceItem> candidates) {}

  public record SourceDiscoveryRequest(
      String country,
      String productProfileZh,
      List<String> buyerRolesZh,
      List<String> projectScenariosZh,
      List<String> excludeTermsZh) {}

  public record SourceDiscoveryJob(
      String id,
      String country,
      String productProfileZh,
      List<String> buyerRolesZh,
      List<String> projectScenariosZh,
      List<String> excludeTermsZh,
      List<String> discoveryQueries,
      String status,
      int candidateCount,
      String searchProvider,
      int expandedUrlCount,
      int filteredUrlCount,
      String message,
      LocalDateTime createdAt,
      LocalDateTime finishedAt) {}

  public record SourceSearchDiagnostics(
      String provider,
      String modeLabelZh,
      boolean configured,
      boolean liveExpansionEnabled,
      String messageZh,
      String nextActionZh) {}

  public record SourceValidationResult(
      String sourceId,
      String status,
      int score,
      String pageType,
      String failureCategory,
      String message,
      String recommendation,
      int evidenceCount,
      boolean promotable,
      LocalDateTime validatedAt) {}

  public record SourceParseProfileRequest(
      String name,
      String sourceType,
      String listItemSelector,
      String companyNameSelector,
      String websiteSelector,
      String excerptSelector,
      String contactRegex,
      String paginationSelector,
      String detailLinkSelector,
      Integer minExpectedItems) {}

  public record SourceParseProfile(
      String id,
      String sourceId,
      String name,
      String status,
      String sourceType,
      String listItemSelector,
      String companyNameSelector,
      String websiteSelector,
      String excerptSelector,
      String contactRegex,
      String paginationSelector,
      String detailLinkSelector,
      int minExpectedItems,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {}

  public record SourceParsedEvidence(String url, String title, String excerpt, String contactSource) {}

  public record SourceParsePreview(
      String sourceId,
      String profileId,
      String status,
      int extractedCount,
      String message,
      List<SourceParsedEvidence> evidencePages) {}

  public record SourceRefreshResult(
      String sourceId,
      String status,
      LocalDateTime refreshedAt,
      String jobId,
      String errorMessage,
      int evidencePages) {}

  public record SourceHealthSummary(
      String sourceId,
      String dataMode,
      String healthStatus,
      String lastFetchStatus,
      String lastError,
      String failureCategory,
      int evidencePages,
      int failedJobs,
      int rateLimitedJobs,
      LocalDateTime nextRefreshAt,
      String recommendation) {}

  public record SourceFetchJob(
      String id,
      String sourceId,
      String status,
      String triggerType,
      String errorMessage,
      String failureCategory,
      int retryCount,
      LocalDateTime createdAt) {}

  public record ContactVerification(
      String contactValue,
      String contactType,
      String status,
      int score,
      List<String> riskLabels,
      String explanation,
      LocalDateTime verifiedAt) {}

  public record LeadEvidencePage(
      String id,
      String leadId,
      String sourceId,
      String url,
      String pageTitle,
      String excerpt,
      String contactSource,
      String dataMode,
      ContactVerification contactVerification,
      LocalDateTime fetchedAt) {}

  public record InquiryItem(
      String sku,
      int quantity,
      BigDecimal costUsd,
      BigDecimal suggestedPriceUsd,
      BigDecimal margin,
      String status) {}

  public record Inquiry(
      String id,
      String customerCompany,
      String country,
      String source,
      String status,
      boolean urgent,
      String rawText,
      List<InquiryItem> items) {}

  public record PendingPricingItem(
      String id,
      String inquiryId,
      String sku,
      int quantity,
      String status,
      LocalDateTime requestedAt,
      BigDecimal costUsd,
      String currency,
      String supplier,
      LocalDateTime validUntil,
      String note,
      LocalDateTime resolvedAt) {
    public PendingPricingItem(
        String id, String inquiryId, String sku, int quantity, String status, LocalDateTime requestedAt) {
      this(id, inquiryId, sku, quantity, status, requestedAt, null, "USD", "", null, "", null);
    }
  }

  public record PendingPricingUpdate(
      BigDecimal costUsd, String currency, String supplier, String validUntil, String note, boolean updateProductCatalog) {}

  public record QuoteRule(
      String id,
      BigDecimal minMargin,
      BigDecimal targetMargin,
      BigDecimal dealMargin,
      BigDecimal exchangeRateBuffer,
      BigDecimal countryAdjustment,
      String customerType,
      BigDecimal customerAdjustment,
      BigDecimal quantityDiscount,
      String specialBrandRules,
      LocalDateTime updatedAt) {}

  public record QuoteRequest(String strategy, boolean requireManualConfirmation) {}

  public record QuoteSuggestion(
      String suggestionId,
      String status,
      Map<String, BigDecimal> prices,
      String currency,
      Map<String, BigDecimal> margin,
      List<String> basis,
      List<String> risks,
      boolean manualConfirmationRequired) {}

  public record QuoteText(String text) {}

  public record QuoteTextRequest(String template, String salesSignature, String deliveryNote) {}

  public record ExportFile(String fileId, String downloadUrl) {}

  public record SavedRecord(String recordId) {}

  public record QuoteRecord(
      String id,
      String inquiryId,
      String customerCompany,
      String currency,
      BigDecimal exchangeRate,
      String exchangeRateSource,
      LocalDateTime exchangeRateFetchedAt,
      String template,
      String quoteText,
      String ruleSnapshot,
      String costSnapshot,
      boolean manualConfirmed,
      LocalDateTime createdAt) {}

  public record OutreachRecord(
      String id, String leadId, String contact, String draftContent, LocalDateTime createdAt) {}

  public record AuditLog(
      String id, String actorUserId, String action, String target, String detail, LocalDateTime createdAt) {}

  public record DashboardMetricCard(String key, String label, String value, String hint, String icon, String tone) {}

  public record DashboardActionItem(String title, String description, String targetModule, String priority, String icon) {}

  public record DashboardRiskItem(String title, String value, String severity, String action) {}

  public record DashboardSummary(
      int highScoreLeads,
      int pendingQuotes,
      BigDecimal weeklyQuoteAmount,
      int followUps,
      List<String> priorityItems,
      List<String> healthItems,
      List<DashboardMetricCard> metricCards,
      List<DashboardActionItem> actionItems,
      List<DashboardRiskItem> riskItems) {}
}
