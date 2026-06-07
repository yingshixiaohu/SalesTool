# Sales Intel Suite

## 视频演示

[![Sales Intel Suite 完整操作演示](assets/demo/sales-intel-full-operation-preview.png)](https://github.com/yingshixiaohu/SalesTool/blob/main/assets/demo/sales-intel-full-operation-demo.mp4)

点击上方预览图，或打开 [GitHub 播放页](https://github.com/yingshixiaohu/SalesTool/blob/main/assets/demo/sales-intel-full-operation-demo.mp4) / [直接 MP4](https://github.com/yingshixiaohu/SalesTool/raw/main/assets/demo/sales-intel-full-operation-demo.mp4)。视频时长 82 秒，覆盖自动获客、线索转询盘、报价工作台、Excel 导出、AI 辅助、系统设置、产品库与源目录、记录跟进和用户权限。

**作品名称：Sales Intel Suite 销售智能套件**

**一句话介绍：**面向外贸和网络销售小团队的私有化销售效率工具，帮助销售从公开线索发现、客户证据判断、询盘处理到辅助报价形成一条可复核的工作流。

## 功能简要说明

Sales Intel Suite 当前聚焦两条主线：

- **目标客户发现：**按国家/地区、产品画像、买家角色和项目场景准备公开源，沉淀证据页，输出可人工复核的候选客户和过滤原因。
- **辅助报价工作台：**支持产品库导入、询盘文本/Excel 处理、产品匹配、待询价补价、报价建议、报价文本和 Excel 报价单导出。
- **AI 辅助：**用于生成客户摘要、沟通草稿、报价建议和销售报告草稿；所有 AI 输出默认需要人工审核。
- **内部管理：**支持登录、基础用户隔离、审计日志、源目录、导出文件存储和轻量运行诊断。

## 关于 JeecgBoot

本项目参考并计划逐步吸收 **JeecgBoot** 开源脚手架的工程能力。JeecgBoot 在本项目中的定位是后台管理、权限体系、代码组织、低代码配置和企业级前后端工程结构的参考底座。

当前公开仓库中的可运行部分以 `src/backend` 的 Spring Boot 服务和 `src/frontend` 的 Vue 3 页面为主；JeecgBoot 相关内容主要作为后续工程化迁移方向，并不代表当前业务模块已经完整迁入 JeecgBoot 全量体系。

## 开源版边界

本仓库是社区/试用版本，保留基础业务流程、接口结构和可运行演示。涉及商业化交付的高质量源策略、深度线索评分、专用站点解析和高级自动化能力不在公开仓库中提供。

## 当前真实状态

当前公开工程是可运行社区版 MVP，不是包含完整商业获客核心的生产级完整系统。

公开版已真实落库和可演示的能力：

- 登录、登出、会话。
- 产品库导入。
- 新建询盘。
- 产品匹配与待询价。
- 报价文本生成。
- Excel 报价导出。
- 报价记录、触达记录、AI 调用记录、审计日志。
- 自动获客证据页、源抓取任务、候选源、正式源。
- 证据页联系方式可信度验证、线索评分解释和风险标签。
- 源健康汇总、基础源级限流、失败原因和下次刷新建议。
- AI Provider 调用记录和本地规则回落记录。
- 报价时点汇率快照和导出文件持久化。
- 报价文件下载成功和下载拒绝审计。

必须如实看待的边界：

- 自动获客已改为公开证据页模式，无证据时返回空线索；但真实源连接器矩阵仍不足，不能说已经具备全球高质量获客能力。
- 联系方式可信度验证是非侵入式风险判断，不是 SMTP 发信验证，也不能保证电话或 WhatsApp 一定可达。
- 默认源目录仍包含 `example.com` 占位源，页面会标记为 `PLACEHOLDER_SOURCE`，不代表真实客户来源。
- 非占位源只有成功抓取并沉淀证据页后才会标记为 `LIVE_PUBLIC_SOURCE`。
- AI 支持 OpenAI 兼容 Provider；未配置真实 Key 或调用失败时会明确回落 `RULE_LOCAL`。
- 汇率支持公开 Provider；失败时会明确标记 `FIXED_VALIDATION_SNAPSHOT`。
- 权限当前是轻量角色判断，不是完整 JeecgBoot 权限体系。

## 目录结构

```text
sales-intel-suite/
  src/
    backend/                    当前可运行 Spring Boot MVP 后端
    frontend/                   当前可运行 Vue3 MVP 前端
    jeecgboot/upstream/         JeecgBoot 官方源码树
      jeecg-boot/               JeecgBoot 后端源码
      jeecgboot-vue3/           JeecgBoot Vue3 前端源码
```

## 本地运行

```powershell
docker compose up -d --build
```

访问：

```text
http://localhost:30080
```

演示账号：

```text
sales@example.com / password
```

## 验证命令

后端测试：

```powershell
cd src/backend
mvn test
```

前端构建：

```powershell
cd src/frontend
npm run build
```

后端打包：

```powershell
cd src/backend
mvn -DskipTests package
```

## 关键文档

公开仓库不包含内部 PRD、OpenSpec、开发过程记录和私有商业策略文档。如需做二次开发，请优先从 `src/backend`、`src/frontend`、`docker-compose.yml` 和 `.env.example` 入手。

## 下一步重点

- 把当前业务迁入 JeecgBoot 正式模块。
- 补完整真实公开源连接器矩阵。
- 建立生产级线索质量评分、联系方式可达性验证和去重反垃圾。
- 增强源刷新策略：时区周六凌晨、失败重试、限流和退避。
- 把前端从单文件 MVP 继续拆成正式页面、路由、状态和权限结构。
