# Brix Enterprise Host

运行壳组装层（Layer 3）：把运行时、适配器、平台模块和插件装成一个可以部署的应用。这里只有依赖、配置和检查它们的测试，没有业务代码，也没有能力的实现。

| 目录 | 是什么 |
|---|---|
| `host-shell-standalone/` | 独立部署的主机：`pom.xml` 列出装哪些模块，`application.yml` 是配置，`docker-compose.yml` 带上数据库、Kafka、Redis 和监控 |
| `host-shell-standalone-web/`、`standalone-web-runtime-profile/` | 控制台的前端主机和它的运行配置 |
| `host-contract-tests/` | 契约测试：组装、清单、启动和持久化隔离 |

怎样组装、怎样加一个插件、改完怎样检查，见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 本地启动

```bash
# 在仓库根目录：主机、PostgreSQL、Kafka、Redis 一起启动
scripts/docker-start.sh
```

业务端口是 8081，只在本机能连；别人从前面的代理进来，代理怎样配见 `.env.example`。健康检查和指标在管理端口 9081，只在容器网络里。要先写哪些变量，见 `host-shell-standalone/.env.example`。

## 许可

Apache License 2.0 - 详见 [LICENSE](LICENSE)
