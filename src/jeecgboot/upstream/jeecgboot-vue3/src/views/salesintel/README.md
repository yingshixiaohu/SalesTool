# SalesIntel JeecgBoot Vue3 页面骨架

> 当前目录是迁移骨架，不参与当前 MVP 前端构建。

## 页面映射

- `dashboard/index.vue` 对应当前 `src/frontend/src/pages/OverviewPage.vue`
- `lead/index.vue` 对应当前 `src/frontend/src/App.vue` 自动获客区域
- `quote/index.vue` 对应当前 `src/frontend/src/App.vue` 报价工作台区域
- `library/index.vue` 对应当前 `src/frontend/src/App.vue` 产品库与源目录区域
- `records/index.vue` 对应当前 `src/frontend/src/pages/RecordsPage.vue`
- `ai/index.vue` 对应当前 `src/frontend/src/pages/AiPage.vue`
- `settings/index.vue` 对应当前设置 Drawer

## 迁移原则

- 使用 JeecgBoot Layout、菜单和权限路由，不保留 MVP 自研登录页。
- API 层应迁移到 JeecgBoot request 封装，并复用 token/租户/用户上下文。
- 先迁移只读页面，再迁移导入、导出、刷新、晋升等写操作。

