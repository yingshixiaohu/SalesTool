# SalesIntel JeecgBoot 业务模块

这个模块是 Sales Intel Suite 从当前轻量 MVP 迁移到 JeecgBoot 的第一版业务迁移桥。

## 已接入

- 产品库：`product_catalog`
- 获客源目录：`source_registry`
- 线索证据页：`lead_evidence_pages`
- 询盘：`inquiries`
- 报价记录：`quote_records`

## 当前边界

- 当前模块提供 JeecgBoot 风格的实体、Mapper、Service、Controller、导入导出入口。
- 当前模块尚未承载自动获客、源刷新、AI 报价、Excel 报价生成等复杂业务动作。
- 当前模块直接映射 MVP 既有表字段，后续如采用 Jeecg 标准 `create_time/update_time` 字段，需要单独做数据迁移。
- `db/salesintel_menu.sql` 已提供菜单、按钮权限和数据权限规则，但真实环境中必须复核 `owner_user_id = #{sys_user_code}` 是否与 JeecgBoot 用户字段一致。
- `db/salesintel_online_form_plan.md` 是 Online 表单生成计划，不直接手写 `onl_cgform_*` 元数据，避免后续升级时配置不可维护。

## 迁移顺序建议

1. 在 JeecgBoot 中加载 `db/salesintel_menu.sql`，先验证菜单和按钮权限。
2. 使用列表页验证五张核心表可分页查询。
3. 再逐步迁移源刷新 Worker、AI Provider、报价导出等写操作。
