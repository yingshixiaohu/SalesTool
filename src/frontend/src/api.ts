const API_BASE = import.meta.env.VITE_API_BASE ?? "";

export type ApiResponse<T> = {
  success: boolean;
  code: number;
  message: string;
  data: T;
};

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const isFormData = init?.body instanceof FormData;
  const response = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: {
      ...(isFormData ? {} : { "Content-Type": "application/json" }),
      Authorization: localStorage.getItem("sales_intel_token") ?? "",
      ...(init?.headers ?? {}),
    },
  });

  const contentType = response.headers.get("content-type") ?? "";
  const json = contentType.includes("application/json")
    ? ((await response.json()) as ApiResponse<T>)
    : ({ success: response.ok, code: response.status, message: response.statusText, data: undefined as T } satisfies ApiResponse<T>);

  if (!response.ok || !json.success) {
    throw new Error(json.message || "Request failed");
  }

  return json.data;
}

export const api = {
  login(payload: { username: string; password: string }) {
    return request<{ token: string; user: User }>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  logout() {
    return request<boolean>("/api/auth/logout", { method: "POST" });
  },
  changePassword(payload: { oldPassword: string; newPassword: string }) {
    return request<boolean>("/api/auth/change-password", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  me() {
    return request<User>("/api/auth/me");
  },
  dashboard() {
    return request<DashboardSummary>("/api/dashboard/summary");
  },
  listUsers() {
    return request<User[]>("/api/users");
  },
  createUser(payload: Partial<User>) {
    return request<User>("/api/users", { method: "POST", body: JSON.stringify(payload) });
  },
  disableUser(userId: string) {
    return request<boolean>(`/api/users/${userId}`, { method: "DELETE" });
  },
  resetPassword(userId: string, newPassword: string) {
    return request<boolean>(`/api/users/${userId}/reset-password`, {
      method: "POST",
      body: JSON.stringify({ newPassword }),
    });
  },
  getPersonalSettings() {
    return request<PersonalSettings>("/api/settings/personal");
  },
  savePersonalSettings(payload: PersonalSettings) {
    return request<PersonalSettings>("/api/settings/personal", {
      method: "PUT",
      body: JSON.stringify(payload),
    });
  },
  getAiSettings() {
    return request<AiSettings>("/api/settings/ai-model");
  },
  saveAiSettings(payload: AiSettings) {
    return request<AiSettings>("/api/settings/ai-model", {
      method: "PUT",
      body: JSON.stringify(payload),
    });
  },
  getSkills() {
    return request<AiSkill[]>("/api/ai/skills");
  },
  runAiSkill(skillCode: string, payload: Record<string, unknown>) {
    return request<{
      invocationId: string;
      status: string;
      executionMode: string;
      latencyMs: number;
      errorMessage: string;
      result: { message: string };
    }>(`/api/ai/skills/${skillCode}/run`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  getAiInvocations() {
    return request<AiInvocation[]>("/api/ai/invocations");
  },
  generateSalesReport() {
    return request<SalesReport>("/api/ai/reports/sales", { method: "POST" });
  },
  listProfiles() {
    return request<ProductProfile[]>("/api/lead/profiles");
  },
  getLeadDictionaries() {
    return request<LeadProfileDictionaries>("/api/lead/profile-dictionaries");
  },
  getProductDictionaries() {
    return request<ProductDictionaries>("/api/lead/product-dictionaries");
  },
  saveProductTerm(payload: ProductTermRequest) {
    return request<ProductTerm>("/api/lead/product-terms", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  saveProfile(payload: ProductProfile) {
    return request<ProductProfile>("/api/lead/profiles", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  startDiscovery(payload: DiscoveryRequest) {
    return request<{ runId: string; status: string }>("/api/lead/discovery-runs", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  getDiscoveryRun(runId: string) {
    return request<DiscoveryRun>(`/api/lead/discovery-runs/${runId}`);
  },
  exportDiscoveryRun(runId: string) {
    return request<{ fileId: string; downloadUrl: string }>(`/api/lead/discovery-runs/${runId}/export`, {
      method: "POST",
    });
  },
  convertLead(leadId: string) {
    return request<{ inquiryId: string }>(`/api/lead/leads/${leadId}/convert-inquiry`, {
      method: "POST",
    });
  },
  updateLeadStatus(leadId: string, status: string) {
    return request<Lead>(`/api/lead/leads/${leadId}/status`, {
      method: "POST",
      body: JSON.stringify({ status }),
    });
  },
  saveLeadFeedback(leadId: string, feedbackType: string, note = "") {
    return request<LeadFeedback>(`/api/lead/leads/${leadId}/feedback`, {
      method: "POST",
      body: JSON.stringify({ feedbackType, note }),
    });
  },
  saveLeadFollowUp(leadId: string, payload: LeadFollowUpRequest) {
    return request<LeadFollowUp>(`/api/lead/leads/${leadId}/follow-ups`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  listLeadFollowUps(leadId: string) {
    return request<LeadFollowUp[]>(`/api/lead/leads/${leadId}/follow-ups`);
  },
  listFollowUps() {
    return request<LeadFollowUp[]>("/api/lead/follow-ups");
  },
  listInquiries() {
    return request<Inquiry[]>("/api/quote/inquiries");
  },
  createInquiry(payload: Partial<Inquiry>) {
    return request<Inquiry>("/api/quote/inquiries", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  importInquiry(file: File, payload: Partial<Inquiry>) {
    const formData = new FormData();
    formData.append("file", file);
    if (payload.customerCompany) formData.append("customerCompany", payload.customerCompany);
    if (payload.country) formData.append("country", payload.country);
    if (payload.source) formData.append("source", payload.source);
    formData.append("urgent", String(Boolean(payload.urgent)));
    if (payload.rawText) formData.append("rawText", payload.rawText);
    return request<Inquiry>("/api/quote/inquiries/import", {
      method: "POST",
      body: formData,
    });
  },
  matchProducts(inquiryId: string) {
    return request<Inquiry>(`/api/quote/inquiries/${inquiryId}/match-products`, { method: "POST" });
  },
  generateAiQuote(inquiryId: string) {
    return request<QuoteSuggestion>(`/api/quote/inquiries/${inquiryId}/ai-quote`, {
      method: "POST",
      body: JSON.stringify({ strategy: "balanced", requireManualConfirmation: true }),
    });
  },
  getQuoteRule() {
    return request<QuoteRule>("/api/quote/quote-rule");
  },
  saveQuoteRule(payload: QuoteRule) {
    return request<QuoteRule>("/api/quote/quote-rule", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  generateQuoteText(inquiryId: string, payload?: QuoteTextRequest) {
    return request<{ text: string }>(`/api/quote/inquiries/${inquiryId}/quote-text`, {
      method: "POST",
      body: payload ? JSON.stringify(payload) : undefined,
    });
  },
  exportQuote(inquiryId: string) {
    return request<{ fileId: string; downloadUrl: string }>(`/api/quote/inquiries/${inquiryId}/export-excel`, {
      method: "POST",
    });
  },
  saveQuote(inquiryId: string) {
    return request<{ recordId: string }>(`/api/quote/inquiries/${inquiryId}/quote-records`, {
      method: "POST",
    });
  },
  listPendingPricing() {
    return request<PendingPricingItem[]>("/api/quote/pending-pricing");
  },
  resolvePendingPricing(pendingId: string, payload: PendingPricingUpdate) {
    return request<PendingPricingItem>(`/api/quote/pending-pricing/${pendingId}/resolve`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  listProducts() {
    return request<Product[]>("/api/library/products");
  },
  importProducts(file: File) {
    const formData = new FormData();
    formData.append("file", file);
    return request<CatalogImportResult>("/api/library/products/import", {
      method: "POST",
      body: formData,
    });
  },
  listSources() {
    return request<SourceLibrary>("/api/library/sources");
  },
  createSourceDiscoveryJob(payload: SourceDiscoveryRequest) {
    return request<SourceDiscoveryJob>("/api/library/source-discovery-jobs", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  listSourceDiscoveryJobs() {
    return request<SourceDiscoveryJob[]>("/api/library/source-discovery-jobs");
  },
  getSourceSearchDiagnostics() {
    return request<SourceSearchDiagnostics>("/api/library/source-search-diagnostics");
  },
  createSource(payload: SourceUpsertRequest) {
    return request<SourceItem>("/api/library/sources", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  updateSource(sourceId: string, payload: SourceUpsertRequest) {
    return request<SourceItem>(`/api/library/sources/${sourceId}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    });
  },
  disableSource(sourceId: string) {
    return request<SourceItem>(`/api/library/sources/${sourceId}`, { method: "DELETE" });
  },
  refreshSource(sourceId: string) {
    return request<SourceRefreshResult>(`/api/library/sources/${sourceId}/refresh`, { method: "POST" });
  },
  validateSource(sourceId: string) {
    return request<SourceValidationResult>(`/api/library/sources/${sourceId}/validate`, { method: "POST" });
  },
  promoteSource(sourceId: string) {
    return request<SourceItem>(`/api/library/sources/${sourceId}/promote`, { method: "POST" });
  },
  listSourceFetchJobs(sourceId: string) {
    return request<SourceFetchJob[]>(`/api/library/sources/${sourceId}/fetch-jobs`);
  },
  listSourceEvidencePages(sourceId: string) {
    return request<LeadEvidencePage[]>(`/api/library/sources/${sourceId}/evidence-pages`);
  },
  getSourceHealth(sourceId: string) {
    return request<SourceHealthSummary>(`/api/library/sources/${sourceId}/health`);
  },
  saveSourceParseProfile(sourceId: string, payload: SourceParseProfileRequest) {
    return request<SourceParseProfile>(`/api/library/sources/${sourceId}/parse-profile`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  listSourceParseProfiles(sourceId: string) {
    return request<SourceParseProfile[]>(`/api/library/sources/${sourceId}/parse-profiles`);
  },
  previewSourceParse(sourceId: string) {
    return request<SourceParsePreview>(`/api/library/sources/${sourceId}/parse-preview`, { method: "POST" });
  },
  listQuoteRecords() {
    return request<QuoteRecord[]>("/api/records/quotes");
  },
  saveOutreach(payload: Partial<OutreachRecord>) {
    return request<{ recordId: string }>("/api/records/outreach", {
      method: "POST",
      body: JSON.stringify(payload),
    });
  },
  listOutreachRecords() {
    return request<OutreachRecord[]>("/api/records/outreach");
  },
  listAuditLogs() {
    return request<AuditLog[]>("/api/records/audit-logs");
  },
};

export type User = {
  id: string;
  tenantId: string;
  name: string;
  username: string;
  roles: string[];
  forcePasswordChange: boolean;
};

export type DashboardSummary = {
  highScoreLeads: number;
  pendingQuotes: number;
  weeklyQuoteAmount: number;
  followUps: number;
  priorityItems: string[];
  healthItems: string[];
  metricCards: DashboardMetricCard[];
  actionItems: DashboardActionItem[];
  riskItems: DashboardRiskItem[];
};

export type DashboardMetricCard = {
  key: string;
  label: string;
  value: string;
  hint: string;
  icon: string;
  tone: string;
};

export type DashboardActionItem = {
  title: string;
  description: string;
  targetModule: string;
  priority: string;
  icon: string;
};

export type DashboardRiskItem = {
  title: string;
  value: string;
  severity: string;
  action: string;
};

export type PersonalSettings = {
  language: string;
  timezone: string;
  currency: string;
  quoteTemplate: string;
  followUpDays: number;
};

export type AiSettings = {
  enabled: boolean;
  provider: string;
  baseUrl: string;
  model: string;
  apiKey: string;
  timeoutSeconds: number;
  maxTokens: number;
  temperature: number;
  monthlyBudget: number;
};

export type AiSkill = {
  code: string;
  name: string;
  description: string;
  status: "ready" | "beta" | "disabled";
};

export type AiInvocation = {
  id: string;
  skillCode: string;
  relatedId: string;
  model: string;
  inputSnapshot: string;
  outputSnapshot: string;
  tokenUsage: number;
  executionMode: string;
  latencyMs: number;
  errorMessage: string;
  createdAt: string;
};

export type SalesReport = {
  title: string;
  generatedAt: string;
  summary: string;
  leadQuality: number;
  quoteRecords: number;
};

export type ProductProfile = {
  id?: string;
  name: string;
  productDescription: string;
  region: string;
  buyerRoles: string[];
  scenarios: string[];
  excludedTerms: string[];
};

export type LeadProfileTerm = {
  id: string;
  type: "buyer_role" | "project_scenario" | "excluded_term";
  labelZh: string;
  aliasesEn: string[];
  normalizedTerms: string[];
  alignmentStatus: "aligned" | "needs_review";
  builtin: boolean;
  usageCount: number;
};

export type LeadProfileDictionaries = {
  buyerRoles: LeadProfileTerm[];
  projectScenarios: LeadProfileTerm[];
  excludedTerms: LeadProfileTerm[];
};

export type ProductTerm = {
  id: string;
  labelZh: string;
  aliasesEn: string[];
  normalizedTerms: string[];
  recommendedSourceTypes: string[];
  defaultBuyerRoles: string[];
  defaultProjectScenarios: string[];
  defaultExcludedTerms: string[];
  alignmentStatus: "aligned" | "needs_review";
  builtin: boolean;
  usageCount: number;
  candidateSourceCount: number;
  formalSourceCount: number;
  acceptedLeadCount: number;
};

export type ProductDictionaries = {
  productTerms: ProductTerm[];
};

export type ProductTermRequest = {
  labelZh: string;
  aliasesEn?: string[];
  normalizedTerms?: string[];
  recommendedSourceTypes?: string[];
  defaultBuyerRoles?: string[];
  defaultProjectScenarios?: string[];
  defaultExcludedTerms?: string[];
};

export type DiscoveryRequest = {
  profileId?: string;
  productDescription?: string;
  region?: string;
  buyerRoles?: string[];
  scenarios?: string[];
  excludedTerms?: string[];
  searchDepth: number;
};

export type Lead = {
  id: string;
  companyName: string;
  region: string;
  website: string;
  route: string;
  score: number;
  status: string;
  summary: string;
  contacts: string[];
  evidence: Array<{ label: string; text: string }>;
};

export type EvidenceFilterReason = {
  code: string;
  labelZh: string;
  count: number;
  explanation: string;
  suggestedAction: string;
};

export type EvidenceFilterSample = {
  evidenceId: string;
  sourceId: string;
  sourceName: string;
  url: string;
  pageTitle: string;
  reasonCode: string;
  reasonLabelZh: string;
  score: number;
  suggestedAction: string;
};

export type EvidenceFilterReport = {
  evidencePages: number;
  acceptedLeads: number;
  rejectedEvidencePages: number;
  reasons: EvidenceFilterReason[];
  samples: EvidenceFilterSample[];
};

export type LeadFeedback = {
  id: string;
  leadId: string;
  evidenceUrl: string;
  feedbackType: string;
  note: string;
  createdAt: string;
};

export type LeadFollowUpRequest = {
  channel: string;
  status: string;
  content: string;
  nextFollowUpAt?: string;
};

export type LeadFollowUp = {
  id: string;
  leadId: string;
  companyName: string;
  channel: string;
  status: string;
  content: string;
  nextFollowUpAt?: string;
  createdAt: string;
};

export type DiscoveryRun = {
  runId: string;
  status: string;
  dataMode: string;
  dataModeNote: string;
  stats: {
    seedCompanies: number;
    highScoreLeads: number;
    reachableLeads: number;
    convertibleLeads: number;
  };
  sourceReadiness: SourceReadinessSummary;
  filterReport: EvidenceFilterReport;
  sourcePlan: SourcePlanItem[];
  leads: Lead[];
};

export type SourceReadinessSummary = {
  selectedSources: number;
  formalSources: number;
  candidateSources: number;
  verifiedSources: number;
  sourcesWithEvidence: number;
  placeholderSources: number;
  searchPlanSources: number;
  stage: string;
  blockerZh: string;
  nextActionZh: string;
};

export type SourcePlanItem = {
  sourceId: string;
  name: string;
  sourceType: string;
  url: string;
  status: string;
  reason: string;
  dataMode: string;
  dataModeNote: string;
  evidencePages: number;
  lastFetchStatus: string;
  lastFetchError: string;
  diagnosticNote: string;
  nextAction: string;
};

export type InquiryItem = {
  sku: string;
  quantity: number;
  costUsd?: number;
  suggestedPriceUsd?: number;
  margin?: number;
  status: string;
};

export type Inquiry = {
  id: string;
  customerCompany: string;
  country: string;
  source: string;
  status: string;
  urgent: boolean;
  rawText: string;
  items: InquiryItem[];
};

export type PendingPricingItem = {
  id: string;
  inquiryId: string;
  sku: string;
  quantity: number;
  status: string;
  requestedAt: string;
  costUsd?: number;
  currency: string;
  supplier: string;
  validUntil?: string;
  note: string;
  resolvedAt?: string;
};

export type PendingPricingUpdate = {
  costUsd: number;
  currency: string;
  supplier: string;
  validUntil?: string;
  note: string;
  updateProductCatalog: boolean;
};

export type QuoteSuggestion = {
  suggestionId: string;
  status: string;
  prices: {
    conservative: number;
    target: number;
    deal: number;
  };
  currency: string;
  margin: {
    conservative: number;
    target: number;
    deal: number;
  };
  basis: string[];
  risks: string[];
  manualConfirmationRequired: boolean;
};

export type QuoteTextRequest = {
  template?: "standard" | "email" | "whatsapp";
  salesSignature?: string;
  deliveryNote?: string;
};

export type QuoteRule = {
  id?: string;
  minMargin: number;
  targetMargin: number;
  dealMargin: number;
  exchangeRateBuffer: number;
  countryAdjustment: number;
  customerType: string;
  customerAdjustment: number;
  quantityDiscount: number;
  specialBrandRules: string;
  updatedAt?: string;
};

export type Product = {
  id: string;
  sku: string;
  name: string;
  brand: string;
  category: string;
  costUsd: number;
  currency: string;
  updatedAt: string;
};

export type CatalogImportResult = {
  versionId: string;
  imported: number;
  created: number;
  updated: number;
  unchanged: number;
  conflicts: number;
  changes: Array<{
    sku: string;
    changeType: string;
    oldCostUsd: string;
    newCostUsd: string;
    oldCurrency: string;
    newCurrency: string;
    note: string;
  }>;
};

export type SourceItem = {
  id: string;
  name: string;
  sourceType: string;
  url: string;
  countries: string[];
  productTags: string[];
  buyerRoles: string[];
  scenarios: string[];
  status: string;
  healthStatus: string;
  refreshPolicy: string;
  refreshTimezone: string;
  refreshCycle: string;
  lastRefreshedAt?: string;
  nextRefreshAt?: string;
  lastFetchStatus: string;
  lastFetchError: string;
  lastFetchJobId: string;
  lastFetchEvidenceCount: number;
  countryFocus: string;
  productCategory: string;
  buyerRoleFocus: string;
  projectScenario: string;
  discoveryQuery: string;
  discoveryConfidence: number;
  discoveryReason: string;
  discoveredAt?: string;
  reviewedByUserId: string;
  reviewedAt?: string;
  validationStatus: string;
  validationScore: number;
  validationFailureCategory: string;
  validationPageType: string;
  validationMessage: string;
  validationRecommendation: string;
  validationEvidenceCount: number;
  validatedAt?: string;
  qualityScore: number;
  candidate: boolean;
  dataMode: string;
  dataModeNote: string;
  channelLabelZh: string;
  targetCustomerLabelsZh: string[];
  industryLabelsZh: string[];
  sourceDescriptionZh: string;
};

export type SourceUpsertRequest = {
  name: string;
  sourceType: string;
  url: string;
  countries: string[];
  productTags: string[];
  buyerRoles: string[];
  scenarios: string[];
  refreshCycle: string;
  refreshTimezone: string;
  qualityScore: number;
};

export type SourceLibrary = {
  formal: SourceItem[];
  candidates: SourceItem[];
};

export type SourceDiscoveryRequest = {
  country: string;
  productProfileZh: string;
  buyerRolesZh: string[];
  projectScenariosZh: string[];
  excludeTermsZh: string[];
};

export type SourceDiscoveryJob = {
  id: string;
  country: string;
  productProfileZh: string;
  buyerRolesZh: string[];
  projectScenariosZh: string[];
  excludeTermsZh: string[];
  discoveryQueries: string[];
  status: string;
  candidateCount: number;
  searchProvider: string;
  expandedUrlCount: number;
  filteredUrlCount: number;
  message: string;
  createdAt: string;
  finishedAt?: string;
};

export type SourceSearchDiagnostics = {
  provider: string;
  modeLabelZh: string;
  configured: boolean;
  liveExpansionEnabled: boolean;
  messageZh: string;
  nextActionZh: string;
};

export type SourceValidationResult = {
  sourceId: string;
  status: string;
  score: number;
  pageType: string;
  failureCategory: string;
  message: string;
  recommendation: string;
  evidenceCount: number;
  promotable: boolean;
  validatedAt: string;
};

export type SourceParseProfileRequest = {
  name: string;
  sourceType: string;
  listItemSelector: string;
  companyNameSelector: string;
  websiteSelector: string;
  excerptSelector: string;
  contactRegex: string;
  paginationSelector: string;
  detailLinkSelector: string;
  minExpectedItems: number;
};

export type SourceParseProfile = SourceParseProfileRequest & {
  id: string;
  sourceId: string;
  status: string;
  createdAt: string;
  updatedAt: string;
};

export type SourceParsedEvidence = {
  url: string;
  title: string;
  excerpt: string;
  contactSource: string;
};

export type SourceParsePreview = {
  sourceId: string;
  profileId: string;
  status: string;
  extractedCount: number;
  message: string;
  evidencePages: SourceParsedEvidence[];
};

export type SourceRefreshResult = {
  sourceId: string;
  status: string;
  refreshedAt: string;
  jobId: string;
  errorMessage: string;
  evidencePages: number;
};

export type SourceHealthSummary = {
  sourceId: string;
  dataMode: string;
  healthStatus: string;
  lastFetchStatus: string;
  lastError: string;
  failureCategory: string;
  evidencePages: number;
  failedJobs: number;
  rateLimitedJobs: number;
  nextRefreshAt?: string;
  recommendation: string;
};

export type SourceFetchJob = {
  id: string;
  sourceId: string;
  status: string;
  triggerType: string;
  errorMessage: string;
  failureCategory: string;
  retryCount: number;
  createdAt: string;
};

export type LeadEvidencePage = {
  id: string;
  leadId?: string;
  sourceId: string;
  url: string;
  pageTitle: string;
  excerpt: string;
  contactSource: string;
  dataMode: string;
  contactVerification: ContactVerification;
  fetchedAt: string;
};

export type ContactVerification = {
  contactValue: string;
  contactType: string;
  status: string;
  score: number;
  riskLabels: string[];
  explanation: string;
  verifiedAt: string;
};

export type QuoteRecord = {
  id: string;
  inquiryId: string;
  customerCompany: string;
  currency: string;
  exchangeRate: number;
  exchangeRateSource: string;
  exchangeRateFetchedAt: string;
  template: string;
  quoteText: string;
  ruleSnapshot: string;
  costSnapshot: string;
  manualConfirmed: boolean;
  createdAt: string;
};

export type OutreachRecord = {
  id: string;
  leadId: string;
  contact: string;
  draftContent: string;
  createdAt: string;
};

export type AuditLog = {
  id: string;
  actorUserId: string;
  action: string;
  target: string;
  detail: string;
  createdAt: string;
};
