INSERT INTO app_users (id, tenant_id, name, username, password_hash, roles, enabled)
SELECT 'u_001', 'tenant_demo', 'Sales User', 'sales@example.com', 'password', 'owner,sales', TRUE
WHERE NOT EXISTS (SELECT 1 FROM app_users WHERE id = 'u_001');

INSERT INTO app_users (id, tenant_id, name, username, password_hash, roles, enabled)
SELECT 'u_002', 'tenant_demo', 'Admin User', 'admin@example.com', 'password', 'admin,owner,sales', TRUE
WHERE NOT EXISTS (SELECT 1 FROM app_users WHERE id = 'u_002');

INSERT INTO personal_settings (user_id, language, timezone, currency, quote_template, follow_up_days)
SELECT 'u_001', 'zh-CN', 'Asia/Shanghai', 'USD', 'standard_export', 3
WHERE NOT EXISTS (SELECT 1 FROM personal_settings WHERE user_id = 'u_001');

INSERT INTO ai_settings (user_id, enabled, provider, base_url, model, api_key_encrypted, timeout_seconds, max_tokens, temperature, monthly_budget)
SELECT 'u_001', TRUE, 'openai', 'https://api.openai.com/v1', 'gpt-4.1-mini', 'sk-****demo', 60, 4000, 0.30, 50.00
WHERE NOT EXISTS (SELECT 1 FROM ai_settings WHERE user_id = 'u_001');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_001', 'tenant_demo', 'u_001', 'C9200L-24T-4G-E', 'Catalyst 9200L 24T', 'Cisco', 'Switch', 412.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_001');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_002', 'tenant_demo', 'u_001', 'FG-100F-BDL-950-12', 'FortiGate 100F Bundle', 'Fortinet', 'Firewall', 1220.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_002');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_003', 'tenant_demo', 'u_001', 'GLC-SX-MMD', 'Gigabit SX Module', 'Cisco', 'Optical Module', 18.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_003');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_004', 'tenant_demo', 'u_001', 'S5735-L24T4S-A1', 'CloudEngine S5735-L24T4S-A1', 'Huawei', 'Switch', 265.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_004');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_005', 'tenant_demo', 'u_001', 'TL-SG3428X', 'JetStream 24-Port Gigabit L2+ Managed Switch', 'TP-Link', 'Switch', 158.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_005');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_006', 'tenant_demo', 'u_001', 'LATITUDE-5450-I5', 'Latitude 5450 Business Laptop i5', 'Dell', 'Business Laptop', 615.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_006');

INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
SELECT 'prod_007', 'tenant_demo', 'u_001', 'IPHONE-15-128', 'iPhone 15 128GB', 'Apple', 'Mobile Device', 705.00, 'USD'
WHERE NOT EXISTS (SELECT 1 FROM product_catalog WHERE id = 'prod_007');

INSERT INTO source_registry (id, tenant_id, name, source_type, url, countries, product_tags, buyer_roles, scenarios, status, health_status, refresh_policy, refresh_timezone, refresh_cycle, last_refreshed_at, next_refresh_at, quality_score, is_candidate)
SELECT 'src_001', 'tenant_demo', 'ICT Exhibitor Directories', 'exhibition', 'https://example.com/ict-exhibitors', 'United Arab Emirates,Saudi Arabia,India,Brazil,Global', 'network equipment,security appliances,industrial devices', 'system integrator,project contractor,distributor', 'data center project,campus network upgrade,industrial automation', 'formal', 'healthy', 'weekly_saturday_early_morning', 'Asia/Dubai', 'weekly', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 88, FALSE
WHERE NOT EXISTS (SELECT 1 FROM source_registry WHERE id = 'src_001');

INSERT INTO source_registry (id, tenant_id, name, source_type, url, countries, product_tags, buyer_roles, scenarios, status, health_status, refresh_policy, refresh_timezone, refresh_cycle, last_refreshed_at, next_refresh_at, quality_score, is_candidate)
SELECT 'src_002', 'tenant_demo', 'Partner And Installer Locators', 'partner_locator', 'https://example.com/partner-locator', 'Global,United States,India,United Arab Emirates,Brazil', 'software,hardware,network equipment,office plugin', 'reseller,system integrator,implementation partner', 'procurement,implementation,maintenance', 'formal', 'healthy', 'weekly_saturday_early_morning', 'UTC', 'weekly', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 84, FALSE
WHERE NOT EXISTS (SELECT 1 FROM source_registry WHERE id = 'src_002');

INSERT INTO source_registry (id, tenant_id, name, source_type, url, countries, product_tags, buyer_roles, scenarios, status, health_status, refresh_policy, refresh_timezone, refresh_cycle, last_refreshed_at, next_refresh_at, quality_score, is_candidate)
SELECT 'src_003', 'tenant_demo', 'Procurement Tender Portals', 'tender', 'https://example.com/tenders', 'Ethiopia,Kenya,Saudi Arabia,Brazil,Global', 'infrastructure,equipment,software,industrial', 'project owner,EPC contractor,procurement manager', 'public procurement,construction project,facility upgrade', 'candidate', 'testing', 'weekly_saturday_early_morning', 'UTC', 'weekly', NULL, CURRENT_TIMESTAMP, 72, TRUE
WHERE NOT EXISTS (SELECT 1 FROM source_registry WHERE id = 'src_003');

INSERT INTO source_refresh_policies (id, source_type, refresh_cycle, refresh_timezone, interval_days, enabled)
SELECT 'policy_exhibition', 'exhibition', 'weekly', 'UTC', 7, TRUE
WHERE NOT EXISTS (SELECT 1 FROM source_refresh_policies WHERE id = 'policy_exhibition');

INSERT INTO source_refresh_policies (id, source_type, refresh_cycle, refresh_timezone, interval_days, enabled)
SELECT 'policy_partner_locator', 'partner_locator', 'biweekly', 'UTC', 14, TRUE
WHERE NOT EXISTS (SELECT 1 FROM source_refresh_policies WHERE id = 'policy_partner_locator');

INSERT INTO source_refresh_policies (id, source_type, refresh_cycle, refresh_timezone, interval_days, enabled)
SELECT 'policy_tender', 'tender', 'daily', 'UTC', 1, TRUE
WHERE NOT EXISTS (SELECT 1 FROM source_refresh_policies WHERE id = 'policy_tender');

INSERT INTO product_profiles (id, tenant_id, owner_user_id, name, product_description, region, buyer_roles, scenarios, excluded_terms)
SELECT 'profile_001', 'tenant_demo', 'u_001', 'Network Equipment Export', 'network equipment, switches, routers, firewalls and optical modules', 'United Arab Emirates', 'system integrator,project contractor,distributor', 'data center project,campus network upgrade', 'consumer,home router'
WHERE NOT EXISTS (SELECT 1 FROM product_profiles WHERE id = 'profile_001');
