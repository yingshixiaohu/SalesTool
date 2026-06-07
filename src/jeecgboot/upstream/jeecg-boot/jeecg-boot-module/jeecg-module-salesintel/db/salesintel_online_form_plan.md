# JeecgBoot Online 表单集成计划

当前先不直接写入 `onl_cgform_head/onl_cgform_field`，原因是 Online 表单元数据字段较多，强行手写容易造成配置不可维护。

## 首批建议生成的 Online 表单

- `product_catalog`：产品库维护，支持 Excel 导入、型号检索、品牌/品类筛选。
- `source_registry`：源目录维护，支持源类型、国家、数据模式、刷新状态筛选。
- `lead_evidence_pages`：证据页查看，只读为主，重点展示 URL、标题、摘录、联系方式来源。
- `inquiries`：询盘队列，支持状态筛选和手动修正。
- `quote_records`：报价记录，支持按客户、汇率来源、确认状态查询。

## 操作步骤

1. 在 JeecgBoot 后台进入 Online 表单开发。
2. 使用“数据库表导入”导入以上五张表。
3. 对 `tenant_id`、`owner_user_id`、`raw_text`、`source_context`、`evidence` 等长字段设置列表隐藏或详情展示。
4. 将生成的 Online 表单菜单挂在 `SalesIntel 销售智能套件` 下。
5. 再根据 `salesintel_menu.sql` 中的数据权限规则补充列表数据隔离。
