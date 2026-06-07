-- SalesIntel JeecgBoot 菜单、按钮权限、数据权限第一版
-- 用途：把迁移页挂进 JeecgBoot 菜单，并给核心表加“只能看自己创建/归属数据”的数据权限参考。
-- 注意：当前 MVP 表使用 tenant_id / owner_user_id；若迁入 Jeecg 标准用户字段，需要同步调整规则。

DELETE FROM sys_permission WHERE id LIKE 'salesintel_%';

INSERT INTO sys_permission
(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('salesintel_root', '', 'SalesIntel 销售智能套件', '/salesintel', 'layouts/default/index', 1, 'SalesIntel', '/salesintel/dashboard', 0, NULL, '1', 60.00, 0, 'ant-design:global-outlined', 0, 0, 0, 0, 'SalesIntel 迁移菜单根节点', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('salesintel_dashboard', 'salesintel_root', '销售总览', '/salesintel/dashboard', 'salesintel/dashboard/index', 1, 'SalesIntelDashboard', NULL, 1, 'salesintel:dashboard:view', '1', 1.00, 0, NULL, 1, 0, 0, 0, '销售总览页', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('salesintel_lead', 'salesintel_root', '自动获客', '/salesintel/lead', 'salesintel/lead/index', 1, 'SalesIntelLead', NULL, 1, 'salesintel:lead:view', '1', 2.00, 0, NULL, 1, 0, 0, 0, '证据页驱动获客页', 'admin', NOW(), NULL, NULL, 0, 1, '1', 0),
('salesintel_quote', 'salesintel_root', '报价工作台', '/salesintel/quote', 'salesintel/quote/index', 1, 'SalesIntelQuote', NULL, 1, 'salesintel:quote:view', '1', 3.00, 0, NULL, 1, 0, 0, 0, '询盘与报价页', 'admin', NOW(), NULL, NULL, 0, 1, '1', 0),
('salesintel_library', 'salesintel_root', '产品与源库', '/salesintel/library', 'salesintel/library/index', 1, 'SalesIntelLibrary', NULL, 1, 'salesintel:library:view', '1', 4.00, 0, NULL, 1, 0, 0, 0, '产品库和源目录页', 'admin', NOW(), NULL, NULL, 0, 1, '1', 0),
('salesintel_records', 'salesintel_root', '记录留痕', '/salesintel/records', 'salesintel/records/index', 1, 'SalesIntelRecords', NULL, 1, 'salesintel:records:view', '1', 5.00, 0, NULL, 1, 0, 0, 0, '报价记录、触达记录和审计页', 'admin', NOW(), NULL, NULL, 0, 1, '1', 0),
('salesintel_ai', 'salesintel_root', 'AI 助手', '/salesintel/ai', 'salesintel/ai/index', 1, 'SalesIntelAi', NULL, 1, 'salesintel:ai:view', '1', 6.00, 0, NULL, 1, 0, 0, 0, 'AI Skills 和调用留痕页', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('salesintel_settings', 'salesintel_root', '基础设置', '/salesintel/settings', 'salesintel/settings/index', 1, 'SalesIntelSettings', NULL, 1, 'salesintel:settings:view', '1', 7.00, 0, NULL, 1, 0, 0, 0, '模型、账号和基础配置页', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO sys_permission
(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('salesintel_lead_refresh', 'salesintel_lead', '刷新源', '', '', 0, NULL, NULL, 2, 'salesintel:lead:refresh', '1', 1.00, 0, NULL, 1, 0, 0, 0, '刷新公开源', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('salesintel_lead_promote', 'salesintel_lead', '晋升候选源', '', '', 0, NULL, NULL, 2, 'salesintel:lead:promote', '1', 2.00, 0, NULL, 1, 0, 0, 0, '候选源晋升为正式源', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('salesintel_quote_export', 'salesintel_quote', '导出报价单', '', '', 0, NULL, NULL, 2, 'salesintel:quote:export', '1', 1.00, 0, NULL, 1, 0, 0, 0, '导出报价 Excel', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('salesintel_library_import', 'salesintel_library', '导入产品库', '', '', 0, NULL, NULL, 2, 'salesintel:library:import', '1', 1.00, 0, NULL, 1, 0, 0, 0, '导入产品 Excel', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

DELETE FROM sys_permission_data_rule WHERE id LIKE 'salesintel_%';

INSERT INTO sys_permission_data_rule
(id, permission_id, rule_name, rule_column, rule_conditions, rule_value, status, create_time, create_by, update_time, update_by)
VALUES
('salesintel_library_owner_rule', 'salesintel_library', '只看本人产品和源数据', 'owner_user_id', '=', '#{sys_user_code}', '1', NOW(), 'admin', NULL, NULL),
('salesintel_lead_tenant_rule', 'salesintel_lead', '只看当前租户证据', 'tenant_id', '=', '#{sys_tenant_id}', '1', NOW(), 'admin', NULL, NULL),
('salesintel_quote_owner_rule', 'salesintel_quote', '只看本人询盘报价', 'owner_user_id', '=', '#{sys_user_code}', '1', NOW(), 'admin', NULL, NULL),
('salesintel_records_owner_rule', 'salesintel_records', '只看本人留痕记录', 'owner_user_id', '=', '#{sys_user_code}', '1', NOW(), 'admin', NULL, NULL);
