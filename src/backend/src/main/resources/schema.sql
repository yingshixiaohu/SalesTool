CREATE TABLE IF NOT EXISTS app_users (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  name VARCHAR(120) NOT NULL,
  username VARCHAR(180) NOT NULL UNIQUE,
  password_hash VARCHAR(180) NOT NULL,
  roles VARCHAR(240) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  failed_login_count INTEGER NOT NULL DEFAULT 0,
  locked_until TIMESTAMP,
  force_password_change BOOLEAN NOT NULL DEFAULT FALSE,
  password_changed_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE app_users ADD COLUMN IF NOT EXISTS failed_login_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS force_password_change BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS password_changed_at TIMESTAMP;

CREATE TABLE IF NOT EXISTS user_sessions (
  token VARCHAR(160) PRIMARY KEY,
  user_id VARCHAR(40) NOT NULL REFERENCES app_users(id),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS personal_settings (
  user_id VARCHAR(40) PRIMARY KEY REFERENCES app_users(id),
  language VARCHAR(40) NOT NULL,
  timezone VARCHAR(80) NOT NULL,
  currency VARCHAR(12) NOT NULL,
  quote_template VARCHAR(80) NOT NULL,
  follow_up_days INTEGER NOT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ai_settings (
  user_id VARCHAR(40) PRIMARY KEY REFERENCES app_users(id),
  enabled BOOLEAN NOT NULL,
  provider VARCHAR(80) NOT NULL,
  base_url VARCHAR(300) NOT NULL,
  model VARCHAR(120) NOT NULL,
  api_key_encrypted VARCHAR(300) NOT NULL,
  timeout_seconds INTEGER NOT NULL,
  max_tokens INTEGER NOT NULL,
  temperature NUMERIC(6,3) NOT NULL,
  monthly_budget NUMERIC(12,2) NOT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS product_catalog (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  sku VARCHAR(120) NOT NULL,
  name VARCHAR(240) NOT NULL,
  brand VARCHAR(120) NOT NULL,
  category VARCHAR(120) NOT NULL,
  cost_usd NUMERIC(12,2) NOT NULL,
  currency VARCHAR(12) NOT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (owner_user_id, sku)
);

CREATE TABLE IF NOT EXISTS catalog_versions (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  file_name VARCHAR(240) NOT NULL,
  imported INTEGER NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS source_registry (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  name VARCHAR(220) NOT NULL,
  source_type VARCHAR(80) NOT NULL,
  url VARCHAR(500) NOT NULL,
  countries VARCHAR(500) NOT NULL,
  product_tags VARCHAR(500) NOT NULL,
  buyer_roles VARCHAR(500) NOT NULL,
  scenarios VARCHAR(500) NOT NULL,
  status VARCHAR(60) NOT NULL,
  health_status VARCHAR(60) NOT NULL,
  refresh_policy VARCHAR(80) NOT NULL,
  refresh_timezone VARCHAR(80) NOT NULL,
  refresh_cycle VARCHAR(80) NOT NULL DEFAULT 'weekly',
  last_refreshed_at TIMESTAMP,
  next_refresh_at TIMESTAMP,
  last_fetch_status VARCHAR(60) NOT NULL DEFAULT 'never',
  last_fetch_error VARCHAR(1000) NOT NULL DEFAULT '',
  last_fetch_job_id VARCHAR(40) NOT NULL DEFAULT '',
  last_fetch_evidence_count INTEGER NOT NULL DEFAULT 0,
  country_focus VARCHAR(120) NOT NULL DEFAULT '',
  product_category VARCHAR(500) NOT NULL DEFAULT '',
  buyer_role_focus VARCHAR(500) NOT NULL DEFAULT '',
  project_scenario VARCHAR(500) NOT NULL DEFAULT '',
  discovery_query VARCHAR(1000) NOT NULL DEFAULT '',
  discovery_confidence INTEGER NOT NULL DEFAULT 0,
  discovery_reason VARCHAR(1000) NOT NULL DEFAULT '',
  discovered_at TIMESTAMP,
  reviewed_by_user_id VARCHAR(40) NOT NULL DEFAULT '',
  reviewed_at TIMESTAMP,
  quality_score INTEGER NOT NULL,
  is_candidate BOOLEAN NOT NULL DEFAULT FALSE
);

ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS refresh_cycle VARCHAR(80) NOT NULL DEFAULT 'weekly';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS next_refresh_at TIMESTAMP;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS last_fetch_status VARCHAR(60) NOT NULL DEFAULT 'never';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS last_fetch_error VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS last_fetch_job_id VARCHAR(40) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS last_fetch_evidence_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS country_focus VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS product_category VARCHAR(500) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS buyer_role_focus VARCHAR(500) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS project_scenario VARCHAR(500) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS discovery_query VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS discovery_confidence INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS discovery_reason VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS discovered_at TIMESTAMP;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS reviewed_by_user_id VARCHAR(40) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS reviewed_at TIMESTAMP;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_status VARCHAR(60) NOT NULL DEFAULT 'unvalidated';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_score INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_failure_category VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_page_type VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_message VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_recommendation VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validation_evidence_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS validated_at TIMESTAMP;

CREATE TABLE IF NOT EXISTS source_discovery_jobs (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  user_id VARCHAR(40) NOT NULL,
  country VARCHAR(120) NOT NULL,
  product_profile_zh VARCHAR(500) NOT NULL,
  buyer_roles_zh VARCHAR(500) NOT NULL,
  project_scenarios_zh VARCHAR(500) NOT NULL,
  exclude_terms_zh VARCHAR(500) NOT NULL DEFAULT '',
  discovery_queries TEXT NOT NULL,
  status VARCHAR(60) NOT NULL,
  candidate_count INTEGER NOT NULL DEFAULT 0,
  search_provider VARCHAR(80) NOT NULL DEFAULT 'disabled',
  expanded_url_count INTEGER NOT NULL DEFAULT 0,
  filtered_url_count INTEGER NOT NULL DEFAULT 0,
  message VARCHAR(1000) NOT NULL DEFAULT '',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at TIMESTAMP
);

ALTER TABLE source_discovery_jobs ADD COLUMN IF NOT EXISTS search_provider VARCHAR(80) NOT NULL DEFAULT 'disabled';
ALTER TABLE source_discovery_jobs ADD COLUMN IF NOT EXISTS expanded_url_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_discovery_jobs ADD COLUMN IF NOT EXISTS filtered_url_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_discovery_jobs ALTER COLUMN discovery_queries SET DATA TYPE TEXT;

CREATE TABLE IF NOT EXISTS source_parse_profiles (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  source_id VARCHAR(40) NOT NULL,
  name VARCHAR(220) NOT NULL,
  status VARCHAR(60) NOT NULL,
  source_type VARCHAR(80) NOT NULL,
  list_item_selector VARCHAR(500) NOT NULL DEFAULT '',
  company_name_selector VARCHAR(500) NOT NULL DEFAULT '',
  website_selector VARCHAR(500) NOT NULL DEFAULT '',
  excerpt_selector VARCHAR(500) NOT NULL DEFAULT '',
  contact_regex VARCHAR(500) NOT NULL DEFAULT '',
  pagination_selector VARCHAR(500) NOT NULL DEFAULT '',
  detail_link_selector VARCHAR(500) NOT NULL DEFAULT '',
  min_expected_items INTEGER NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS source_parse_attempts (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  source_id VARCHAR(40) NOT NULL,
  profile_id VARCHAR(40) NOT NULL DEFAULT '',
  status VARCHAR(60) NOT NULL,
  extracted_count INTEGER NOT NULL DEFAULT 0,
  message VARCHAR(1000) NOT NULL DEFAULT '',
  sample_url VARCHAR(500) NOT NULL DEFAULT '',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS active_parse_profile_id VARCHAR(40) NOT NULL DEFAULT '';
ALTER TABLE source_registry ADD COLUMN IF NOT EXISTS parse_status VARCHAR(60) NOT NULL DEFAULT 'unconfigured';

CREATE TABLE IF NOT EXISTS source_refresh_policies (
  id VARCHAR(40) PRIMARY KEY,
  source_type VARCHAR(80) NOT NULL,
  refresh_cycle VARCHAR(80) NOT NULL,
  refresh_timezone VARCHAR(80) NOT NULL,
  interval_days INTEGER NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS source_fetch_jobs (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  source_id VARCHAR(40) NOT NULL,
  status VARCHAR(40) NOT NULL,
  trigger_type VARCHAR(40) NOT NULL,
  started_at TIMESTAMP,
  finished_at TIMESTAMP,
  error_message VARCHAR(1000) NOT NULL DEFAULT '',
  failure_category VARCHAR(80) NOT NULL DEFAULT '',
  retry_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS source_validation_jobs (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  source_id VARCHAR(40) NOT NULL,
  status VARCHAR(60) NOT NULL,
  score INTEGER NOT NULL DEFAULT 0,
  page_type VARCHAR(80) NOT NULL DEFAULT '',
  failure_category VARCHAR(80) NOT NULL DEFAULT '',
  message VARCHAR(1000) NOT NULL DEFAULT '',
  recommendation VARCHAR(1000) NOT NULL DEFAULT '',
  evidence_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE source_fetch_jobs ADD COLUMN IF NOT EXISTS failure_category VARCHAR(80) NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS source_fetch_locks (
  tenant_id VARCHAR(40) NOT NULL,
  source_id VARCHAR(40) NOT NULL,
  job_id VARCHAR(40) NOT NULL,
  locked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (tenant_id, source_id)
);

CREATE TABLE IF NOT EXISTS lead_evidence_pages (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40),
  source_id VARCHAR(40),
  url VARCHAR(800) NOT NULL,
  page_title VARCHAR(500) NOT NULL,
  excerpt VARCHAR(2000) NOT NULL,
  contact_source VARCHAR(500) NOT NULL,
  data_mode VARCHAR(80) NOT NULL,
  fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS lead_contact_verifications (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  source_id VARCHAR(40) NOT NULL,
  evidence_page_id VARCHAR(40) NOT NULL,
  contact_value VARCHAR(500) NOT NULL,
  contact_type VARCHAR(60) NOT NULL,
  status VARCHAR(80) NOT NULL,
  score INTEGER NOT NULL,
  risk_labels VARCHAR(1000) NOT NULL,
  explanation VARCHAR(1000) NOT NULL,
  verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_lead_contact_verifications_evidence
ON lead_contact_verifications (tenant_id, evidence_page_id);

DELETE FROM lead_evidence_pages
WHERE id IN (
  SELECT id
  FROM (
    SELECT id,
           ROW_NUMBER() OVER (
             PARTITION BY tenant_id, source_id, url
             ORDER BY fetched_at DESC, id DESC
           ) AS duplicate_rank
    FROM lead_evidence_pages
  ) ranked_evidence
  WHERE duplicate_rank > 1
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_lead_evidence_pages_source_url
ON lead_evidence_pages (tenant_id, source_id, url);

CREATE TABLE IF NOT EXISTS product_profiles (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  name VARCHAR(160) NOT NULL,
  product_description VARCHAR(1200) NOT NULL,
  region VARCHAR(120) NOT NULL,
  buyer_roles VARCHAR(500) NOT NULL,
  scenarios VARCHAR(500) NOT NULL,
  excluded_terms VARCHAR(500) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS lead_profile_terms (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  term_type VARCHAR(60) NOT NULL,
  label_zh VARCHAR(160) NOT NULL,
  aliases_en VARCHAR(1000) NOT NULL DEFAULT '',
  normalized_terms VARCHAR(1000) NOT NULL DEFAULT '',
  alignment_status VARCHAR(60) NOT NULL DEFAULT 'needs_review',
  builtin BOOLEAN NOT NULL DEFAULT FALSE,
  usage_count INTEGER NOT NULL DEFAULT 0,
  sort_order INTEGER NOT NULL DEFAULT 100,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (tenant_id, owner_user_id, term_type, label_zh)
);

CREATE TABLE IF NOT EXISTS lead_product_terms (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  label_zh VARCHAR(160) NOT NULL,
  aliases_en VARCHAR(1000) NOT NULL DEFAULT '',
  normalized_terms VARCHAR(1000) NOT NULL DEFAULT '',
  recommended_source_types VARCHAR(500) NOT NULL DEFAULT '',
  default_buyer_roles VARCHAR(500) NOT NULL DEFAULT '',
  default_project_scenarios VARCHAR(500) NOT NULL DEFAULT '',
  default_excluded_terms VARCHAR(500) NOT NULL DEFAULT '',
  alignment_status VARCHAR(60) NOT NULL DEFAULT 'needs_review',
  builtin BOOLEAN NOT NULL DEFAULT FALSE,
  usage_count INTEGER NOT NULL DEFAULT 0,
  sort_order INTEGER NOT NULL DEFAULT 100,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (tenant_id, owner_user_id, label_zh)
);

CREATE TABLE IF NOT EXISTS discovery_runs (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  product_description VARCHAR(1200) NOT NULL,
  region VARCHAR(120) NOT NULL,
  buyer_roles VARCHAR(500) NOT NULL,
  scenarios VARCHAR(500) NOT NULL,
  status VARCHAR(60) NOT NULL,
  seed_companies INTEGER NOT NULL,
  high_score_leads INTEGER NOT NULL,
  reachable_leads INTEGER NOT NULL,
  convertible_leads INTEGER NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS source_plan_items (
  id VARCHAR(40) PRIMARY KEY,
  run_id VARCHAR(40) NOT NULL REFERENCES discovery_runs(id) ON DELETE CASCADE,
  source_id VARCHAR(40) NOT NULL DEFAULT '',
  name VARCHAR(220) NOT NULL,
  source_type VARCHAR(80) NOT NULL DEFAULT '',
  url VARCHAR(800) NOT NULL DEFAULT '',
  status VARCHAR(60) NOT NULL,
  reason VARCHAR(500) NOT NULL,
  data_mode VARCHAR(80) NOT NULL DEFAULT '',
  data_mode_note VARCHAR(1000) NOT NULL DEFAULT '',
  evidence_pages INTEGER NOT NULL DEFAULT 0,
  last_fetch_status VARCHAR(60) NOT NULL DEFAULT '',
  last_fetch_error VARCHAR(1000) NOT NULL DEFAULT '',
  diagnostic_note VARCHAR(1000) NOT NULL DEFAULT '',
  next_action VARCHAR(1000) NOT NULL DEFAULT ''
);

ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS source_id VARCHAR(40) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS source_type VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS url VARCHAR(800) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS data_mode VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS data_mode_note VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS evidence_pages INTEGER NOT NULL DEFAULT 0;
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS last_fetch_status VARCHAR(60) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS last_fetch_error VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS diagnostic_note VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE source_plan_items ADD COLUMN IF NOT EXISTS next_action VARCHAR(1000) NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS leads (
  id VARCHAR(40) PRIMARY KEY,
  run_id VARCHAR(40) NOT NULL REFERENCES discovery_runs(id) ON DELETE CASCADE,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  company_name VARCHAR(220) NOT NULL,
  region VARCHAR(120) NOT NULL,
  website VARCHAR(500) NOT NULL,
  route VARCHAR(120) NOT NULL,
  score INTEGER NOT NULL,
  status VARCHAR(80) NOT NULL DEFAULT '待审核',
  summary VARCHAR(1200) NOT NULL,
  contacts VARCHAR(1000) NOT NULL,
  evidence VARCHAR(2000) NOT NULL,
  converted BOOLEAN NOT NULL DEFAULT FALSE
);

ALTER TABLE leads ADD COLUMN IF NOT EXISTS status VARCHAR(80) NOT NULL DEFAULT '待审核';

CREATE TABLE IF NOT EXISTS lead_feedback (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40),
  evidence_url VARCHAR(800) NOT NULL DEFAULT '',
  feedback_type VARCHAR(80) NOT NULL,
  note VARCHAR(1000) NOT NULL DEFAULT '',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS lead_followups (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40) NOT NULL REFERENCES leads(id) ON DELETE CASCADE,
  channel VARCHAR(80) NOT NULL,
  status VARCHAR(80) NOT NULL,
  content VARCHAR(2000) NOT NULL,
  next_follow_up_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS inquiries (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  customer_company VARCHAR(220) NOT NULL,
  country VARCHAR(120) NOT NULL,
  source VARCHAR(160) NOT NULL,
  status VARCHAR(80) NOT NULL,
  urgent BOOLEAN NOT NULL,
  raw_text VARCHAR(2000) NOT NULL,
  source_context VARCHAR(2000) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS inquiry_items (
  id VARCHAR(40) PRIMARY KEY,
  inquiry_id VARCHAR(40) NOT NULL REFERENCES inquiries(id) ON DELETE CASCADE,
  sku VARCHAR(120) NOT NULL,
  quantity INTEGER NOT NULL,
  cost_usd NUMERIC(12,2),
  suggested_price_usd NUMERIC(12,2),
  margin NUMERIC(8,4),
  status VARCHAR(80) NOT NULL
);

CREATE TABLE IF NOT EXISTS pending_pricing (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  inquiry_id VARCHAR(40) NOT NULL REFERENCES inquiries(id) ON DELETE CASCADE,
  sku VARCHAR(120) NOT NULL,
  quantity INTEGER NOT NULL,
  status VARCHAR(80) NOT NULL,
  cost_usd NUMERIC(12,2),
  currency VARCHAR(12) NOT NULL DEFAULT 'USD',
  supplier VARCHAR(220) NOT NULL DEFAULT '',
  valid_until TIMESTAMP,
  note VARCHAR(1000) NOT NULL DEFAULT '',
  resolved_at TIMESTAMP,
  requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE pending_pricing ADD COLUMN IF NOT EXISTS cost_usd NUMERIC(12,2);
ALTER TABLE pending_pricing ADD COLUMN IF NOT EXISTS currency VARCHAR(12) NOT NULL DEFAULT 'USD';
ALTER TABLE pending_pricing ADD COLUMN IF NOT EXISTS supplier VARCHAR(220) NOT NULL DEFAULT '';
ALTER TABLE pending_pricing ADD COLUMN IF NOT EXISTS valid_until TIMESTAMP;
ALTER TABLE pending_pricing ADD COLUMN IF NOT EXISTS note VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE pending_pricing ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP;

CREATE TABLE IF NOT EXISTS quote_rules (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  min_margin NUMERIC(8,4) NOT NULL DEFAULT 0.1200,
  target_margin NUMERIC(8,4) NOT NULL DEFAULT 0.2100,
  deal_margin NUMERIC(8,4) NOT NULL DEFAULT 0.1600,
  exchange_rate_buffer NUMERIC(8,4) NOT NULL DEFAULT 0.0150,
  country_adjustment NUMERIC(8,4) NOT NULL DEFAULT 0.0000,
  customer_type VARCHAR(80) NOT NULL DEFAULT '新客户',
  customer_adjustment NUMERIC(8,4) NOT NULL DEFAULT 0.0000,
  quantity_discount NUMERIC(8,4) NOT NULL DEFAULT 0.0000,
  special_brand_rules VARCHAR(1200) NOT NULL DEFAULT '',
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (tenant_id, owner_user_id)
);

CREATE TABLE IF NOT EXISTS quote_records (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  inquiry_id VARCHAR(40) NOT NULL REFERENCES inquiries(id) ON DELETE CASCADE,
  customer_company VARCHAR(220) NOT NULL,
  currency VARCHAR(12) NOT NULL,
  exchange_rate NUMERIC(12,4) NOT NULL,
  exchange_rate_source VARCHAR(160) NOT NULL DEFAULT 'FIXED_VALIDATION_SNAPSHOT',
  exchange_rate_fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  template VARCHAR(80) NOT NULL,
  quote_text VARCHAR(3000) NOT NULL,
  rule_snapshot VARCHAR(4000) NOT NULL DEFAULT '',
  cost_snapshot VARCHAR(4000) NOT NULL DEFAULT '',
  ai_suggestion VARCHAR(3000) NOT NULL,
  manual_confirmed BOOLEAN NOT NULL,
  file_id VARCHAR(40) NOT NULL DEFAULT '',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE quote_records ADD COLUMN IF NOT EXISTS exchange_rate_source VARCHAR(160) NOT NULL DEFAULT 'FIXED_VALIDATION_SNAPSHOT';
ALTER TABLE quote_records ADD COLUMN IF NOT EXISTS exchange_rate_fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE quote_records ADD COLUMN IF NOT EXISTS rule_snapshot VARCHAR(4000) NOT NULL DEFAULT '';
ALTER TABLE quote_records ADD COLUMN IF NOT EXISTS cost_snapshot VARCHAR(4000) NOT NULL DEFAULT '';
ALTER TABLE quote_records ADD COLUMN IF NOT EXISTS file_id VARCHAR(40) NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS exported_files (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  file_name VARCHAR(240) NOT NULL,
  content_type VARCHAR(240) NOT NULL,
  content BYTEA NOT NULL,
  storage_backend VARCHAR(40) NOT NULL DEFAULT 'database',
  storage_path VARCHAR(800) NOT NULL DEFAULT '',
  expires_at TIMESTAMP,
  downloaded_count INTEGER NOT NULL DEFAULT 0,
  last_downloaded_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE exported_files ADD COLUMN IF NOT EXISTS storage_backend VARCHAR(40) NOT NULL DEFAULT 'database';
ALTER TABLE exported_files ADD COLUMN IF NOT EXISTS storage_path VARCHAR(800) NOT NULL DEFAULT '';
ALTER TABLE exported_files ADD COLUMN IF NOT EXISTS expires_at TIMESTAMP;
ALTER TABLE exported_files ADD COLUMN IF NOT EXISTS downloaded_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE exported_files ADD COLUMN IF NOT EXISTS last_downloaded_at TIMESTAMP;

CREATE TABLE IF NOT EXISTS outreach_records (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40),
  contact VARCHAR(240) NOT NULL,
  draft_content VARCHAR(3000) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ai_invocations (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  owner_user_id VARCHAR(40) NOT NULL,
  skill_code VARCHAR(120) NOT NULL,
  related_id VARCHAR(80) NOT NULL,
  model VARCHAR(120) NOT NULL,
  input_snapshot VARCHAR(4000) NOT NULL,
  output_snapshot VARCHAR(4000) NOT NULL,
  token_usage INTEGER NOT NULL,
  execution_mode VARCHAR(80) NOT NULL DEFAULT 'RULE_LOCAL',
  latency_ms INTEGER NOT NULL DEFAULT 0,
  error_message VARCHAR(1000) NOT NULL DEFAULT '',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE ai_invocations ADD COLUMN IF NOT EXISTS execution_mode VARCHAR(80) NOT NULL DEFAULT 'RULE_LOCAL';
ALTER TABLE ai_invocations ADD COLUMN IF NOT EXISTS latency_ms INTEGER NOT NULL DEFAULT 0;
ALTER TABLE ai_invocations ADD COLUMN IF NOT EXISTS error_message VARCHAR(1000) NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS audit_logs (
  id VARCHAR(40) PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  actor_user_id VARCHAR(40) NOT NULL,
  action VARCHAR(120) NOT NULL,
  target VARCHAR(500) NOT NULL,
  detail VARCHAR(1000) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
