# Changelog

本文件记录 Brix Enterprise Solutions 的所有重要变更。

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### 删除

- 退役 11 个旧业务插件：app-booking、app-carousel、app-case、app-compliance、app-contracts、app-identity、app-intake、app-messenger、app-partners、app-products、app-storage，连同只给它们用的 `shared-events`、`e2e-tests` 和 `scripts`（负责人 2026-12-19 决定，标准链路收敛清单 45a、45b）。最后一个带着它们的提交是 `5bf5073`。
  - 主机不再提供它们的接口：`/api/app-booking/**`、`/api/carousels/**`、`/api/v1/case/**`、`/api/contracts/**`、`/api/v1/messenger/**`、`/api/v1/partners/**`、`/api/v1/products/**`、`/api/storage/**`、`/api/v1/storage/avatar/**` 都回 404。compliance、intake 本来就不在主机里。
  - 它们建过的数据库表、迁移记录和数据都没有动，要不要删另外决定。

### 变更

#### tenant (租户)
- **app-tenant 按当前契约重写，装进独立主机**（标准链路收敛清单 45c）。插件 id 由 `brix-app-tenant` 改为 `app-tenant`。
  - 现在管每个租户的一份机构资料：联系人（本租户的一名有效成员）和一段介绍。租户的第一位所有者接受邀请时，插件建好资料，联系人就是这位所有者。
  - `GET /api/app-tenant/organization-profile` 看资料，租户的所有成员都可以；`PUT` 同一地址改资料，只许所有者和管理员。`PUT` 要带 `Idempotency-Key`，请求里的 `version` 是读到的版本，已经被别人改过就回 409；还没有资料的租户用 `version: 0` 建。
  - 每次改动发一个事件 `TenantOrganizationProfileChanged`，只带租户、联系人的成员 id 和版本，不带介绍的内容。
  - 失败的码：`app-tenant.profile_not_found`（404）、`app-tenant.contact_not_active`（400）、`app-tenant.profile_changed`（409）。
- **旧版 app-tenant 删除**：`/api/v1/tenants/**` 那组接口、租户管理页面（tenant-ui-web、tenant-shared），以及第二套租户目录和成员表 `app_tenant_record`、`app_tenant_member`。旧版不在任何主机里，平台的租户和成员只归 `platform-tenant` 管（多租户蓝图 OWNER-001、OWNER-003）。

---

## [3.2.0] - 2026-02-13

### 新增

#### identity (身份认证)
- **identity-ui-web**: 完成前后端分离重构
  - 新增 Repository 层（数据仓库模式）
  - 新增 Hooks 层（业务逻辑编排）
  - 页面组件简化为纯 UI 渲染
- **identity-server**: 完善 Manifest 权限声明

#### booking (预约管理)
- **booking-ui-web**: 完成前后端分离重构
  - 新增 Repository 层和 Hooks 层
  - 新增时间槽选择组件
- **booking-server**: 新增资源锁定机制

#### messenger (消息通知)
- **messenger-ui-web**: 完成前后端分离重构
  - 新增实时消息 WebSocket 支持
- **messenger-server**: 新增消息推送队列

#### partners (合作伙伴)
- **partners-ui-web**: 完成前后端分离重构
  - 新增合同管理功能

### 变更
- **全局**: 统一 Repository 模式和 Hooks 模式
- **依赖更新**: 升级 React Query 至 v5，支持更好的缓存管理

### 修复
- 修复用户列表分页状态不正确问题
- 修复预约时间槽并发预定问题
- 修复消息通知已读状态不同步问题

### 删除
- 移除废弃的迁移脚本（4个）
- 移除 .bak 备份文件（7个）

---

## [3.1.0] - 2026-01-15

### 新增

#### 业务插件
- **app-identity** - 身份认证
  - 用户管理、角色权限、JWT 认证
- **app-booking** - 预约管理
  - 资源预约、时间槽管理
- **app-messenger** - 消息通知
  - 站内信、邮件、SMS 通知
- **app-partners** - 合作伙伴
  - 供应商管理、合同管理
- **app-products** - 产品管理
  - 产品目录、SKU 管理
- **app-storage** - 文件存储
  - 文件上传、OSS 集成
- **app-carousel** - 轮播图
  - 首页轮播、内容管理
- **app-contracts** - 合同管理
  - 合同模板、电子签章

### 变更
- 所有插件采用 DDD 分层架构
- 前端统一使用 Manifest 声明路由和权限

---

## [3.0.0] - 2025-12-01

### 新增
- **插件化架构**: 将业务功能拆分为独立插件
- **Manifest 声明**: 路由和权限通过 Manifest 配置

### 重大变更
- 从单体应用迁移到插件化架构
- 每个业务模块独立部署

---

## [2.x] - 归档版本

2.x 版本已归档，不再维护。请升级到 3.x。

---

[3.2.0]: https://github.com/brix-platform/brix-enterprise/compare/v3.1.0...v3.2.0
[3.1.0]: https://github.com/brix-platform/brix-enterprise/compare/v3.0.0...v3.1.0
[3.0.0]: https://github.com/brix-platform/brix-enterprise/releases/tag/v3.0.0
