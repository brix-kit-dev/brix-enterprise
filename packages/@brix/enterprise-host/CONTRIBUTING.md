# 给 enterprise-host 提交改动

`enterprise-host` 是主机层（Layer 3）：把运行时、适配器、平台模块和插件装成一个可以部署的应用。这里只有依赖、配置和检查它们的测试，没有业务代码，也没有能力的实现。

开发方法、门禁和架构基线见仓库根目录的 `AGENTS.md`。

## 有什么

| 目录 | 是什么 |
|---|---|
| `host-shell-standalone/` | 独立部署的主机：`pom.xml` 列出装哪些模块，`application.yml` 是配置，`docker-compose.yml` 带上数据库、Kafka、Redis 和监控 |
| `host-shell-standalone-web/`、`standalone-web-runtime-profile/` | 控制台的前端主机和它的运行配置 |
| `host-shell-embedded/` | 嵌入式主机，没有部署 |
| `host-contract-tests/` | 契约测试：组装、清单、启动和持久化隔离 |

## 主机怎样组装

- **依赖。** `host-shell-standalone/pom.xml` 列出模块。运行时、适配器和平台模块各自带着 Spring 自动配置。插件是一个 `*-server` 构件，带清单 `META-INF/brix/plugin-manifest.yaml` 和一个 `BrixPlugin`，由运行时发现。主机不 `@Import` 它们的类，也不扫描它们的包。
- **配置。** 都在 `application.yml`，环境相关的值从环境变量来。`brix.runtime-shell.required-plugins` 和 `required-operational-modules` 列出缺了就不启动的模块，其余模块起不来时主机不装它并告警。
- **启动类。** 整个主机的 Java 代码就是下面这个类，加一个 Bean：运行时不能继续时怎样结束进程（`RuntimeShellFatalAction`）。

```java
@SpringBootApplication
public class ShellApplication {

    public static void main(String[] args) {
        RuntimeShellBootstrap.start(SpringApplication.run(ShellApplication.class, args));
    }
}
```

## 加一个插件

1. 在 `host-shell-standalone/pom.xml` 加它的 `*-server` 构件。
2. 主机少了它就不该启动的，写进 `application.yml` 的 `brix.runtime-shell.required-plugins`。
3. 它的清单声明了外部服务的，把地址写在 `brix.external-services` 下。
4. 更新 `HostPluginsTest`：它列着主机带的插件。

插件自己的迁移、端点、权限和消息都写在它的清单里，主机不用再配。

## 规矩

- 每一项设置都要有代码读，compose 给主机的每个环境变量也是：`HostSettingsTest` 逐项核对，没人读的让构建失败。
- 宿主和平台的配置项都在 `application.yml` 定义；插件不注入 Spring 配置。给插件读设置的能力（根 §4.7 的 `ConfigCapability`）还没有做，第一个要它的插件接入之前先做。
- 密码和密钥只从环境变量来，不进仓库。要写哪些变量见 `host-shell-standalone/.env.example`。

## 检查

构建要用到 brix 仓库的构件：先在旁边的 brix 里跑 `mvn install -DskipTests`，再在本仓库的根目录跑：

```bash
mvn -pl packages/@brix/enterprise-host/host-shell-standalone,packages/@brix/enterprise-host/host-contract-tests -am verify
```

本地起整套环境用 `scripts/docker-start.sh`。
