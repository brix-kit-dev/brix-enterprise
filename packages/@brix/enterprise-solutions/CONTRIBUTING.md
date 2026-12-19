# 参与 Brix Enterprise Solutions

插件怎样写、看哪份指南、有哪些例子，见 [README](README.md)。这里只说改这个目录时要做的事。

## 环境

JDK 17 以上、Maven 3.8 以上。brix 仓库放在本仓库旁边（`../brix`），先在 brix 里 `mvn install`，本仓库才能编译。

## 提交之前

```bash
# 编译，跑测试和架构守卫
mvn clean verify

# 在仓库根目录核对：每个模块跑自己那种守卫档案，api 只依赖契约，契约带锁
python3 scripts/check_guard_profiles.py
python3 scripts/check_contract_locks.py
```

- 跨插件只走事件、命令、查询，不依赖别的插件的 core 或 server。
- 接口、事件、命令、查询、任务、权限、数据库迁移都写在插件的 `plugin-manifest.yaml` 里；清单没写的，运行时不给。
- 契约先写 Schema，Java 类型由它生成。已经发布的 Schema 不改，只加新版本。
- 数据库结构只由插件自己的迁移文件改。

提交信息写成 `类型(范围): 说明`，类型用 feat、fix、refactor、test、docs。开发方法和架构规则见仓库根目录的 `AGENTS.md`。
