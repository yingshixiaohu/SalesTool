# JeecgBoot SalesIntel 业务模块骨架

> 当前目录是迁移骨架，不参与当前 Docker MVP 构建，也尚未注册到 JeecgBoot 父 `pom.xml`。

## 迁移目标

- 复用 JeecgBoot 的登录、用户、角色、菜单、按钮权限和数据权限。
- 将当前 `src/backend` 中的销售智能业务逐步迁移到 `org.jeecg.modules.salesintel`。
- 保留当前 MVP 作为可运行验证系统，迁移完成前不破坏现有 `docker compose up -d --build` 入口。

## 包结构

```text
org.jeecg.modules.salesintel
  controller/   REST 控制器，替代当前 com.salesintel.api
  service/      业务接口，替代当前 com.salesintel.service
  service/impl/ 业务实现
  mapper/       MyBatis Plus Mapper
  entity/       数据库实体
  dto/          入参对象
  vo/           出参对象
```

## 迁移批次

1. 产品库、询盘、报价、报价记录、导出文件。
2. 源目录、证据页、自动获客、线索转询盘。
3. AI Provider 调用留痕、汇率快照、审计记录。
4. 使用 JeecgBoot 菜单和数据权限替代当前轻量鉴权。

