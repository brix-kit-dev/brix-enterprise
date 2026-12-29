/*
 * Copyright 2026 Brix Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.brix.host.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * Contract checks for the Phase 8 real Host composition and E2E script path.
 *
 * <p>The test intentionally inspects deployment descriptors rather than Host
 * source code. Phase 8 requires static Host assembly and support scripts; it
 * must not introduce Host business handlers or a second endpoint publication
 * path.</p>
 *
 * @author Brix Architecture Team
 * @since 3.0.10
 */
class Phase8HostCompositionContractTest {

    private static final Path MODULE_DIR = Path.of(System.getProperty("user.dir"));
    private static final Path STANDALONE_DIR = MODULE_DIR.resolve("../host-shell-standalone").normalize();
    private static final Path REMOTE_DEPLOY_DIR = MODULE_DIR.resolve("../../../../scripts/remote-deploy").normalize();

    @Test
    void standaloneHostAssemblesRequiredOperationalDataOwnerNotificationAndTenantPlugin() throws IOException {
        String pom = read(STANDALONE_DIR.resolve("pom.xml"));
        String yaml = read(STANDALONE_DIR.resolve("src/main/resources/application.yml"));
        String autoConfiguration = read(STANDALONE_DIR.resolve(
            "src/main/java/io/brix/enterprise/host/standalone/config/StandaloneShellAutoConfiguration.java"));

        assertThat(pom)
            .contains("<artifactId>platform-admin</artifactId>")
            .contains("<artifactId>platform-identity</artifactId>")
            .contains("<artifactId>platform-audit-server</artifactId>")
            .contains("<artifactId>infra-adapter-idgen</artifactId>")
            .contains("<artifactId>platform-tenant</artifactId>")
            .contains("<artifactId>platform-notification</artifactId>")
            .contains("<artifactId>infra-adapter-email-smtp</artifactId>")
            .contains("<artifactId>infra-adapter-identity-provider</artifactId>")
            .contains("<artifactId>infra-adapter-outbox</artifactId>")
            .doesNotContain("<artifactId>infra-adapter-kafka-outbox</artifactId>")
            // app-tenant is the one business plugin; the others were retired on 2026-12-19 (standard-link plan §11.1,
            // points 45a and 45c).
            .containsOnlyOnce("<groupId>io.brix.enterprise.solutions</groupId>")
            .contains("<artifactId>tenant-server</artifactId>");
        assertThat(yaml)
            .contains("capability:")
            .contains("validate-on-startup: true")
            .contains("- io.runtime.sdk.capability.StateStoreCapability")
            // The Host has no event bus of its own; naming it in brix.capability.required stops the Host (D249, D259).
            .doesNotContain("io.runtime.sdk.capability.EventBusCapability")
            .contains("host-mode: STANDALONE")
            .contains("required-operational-modules:")
            .contains("- platform-admin")
            .contains("required-plugins:")
            .contains("- platform-identity")
            .contains("- platform-audit")
            .contains("- platform-tenant")
            .contains("- app-tenant")
            // The manifests name the migrations; the Host lists none (standard-link plan point 45s-1, D337).
            .doesNotContain("migration:")
            .contains("- io.brix.platform.audit.internal.PlatformAuditAdministration")
            .contains("- io.runtime.sdk.capability.IdGeneratorCapability")
            .contains("strategy: snowflake")
            .contains("relay:")
            .contains("enabled: ${BRIX_OUTBOX_RELAY_ENABLED:true}")
            .contains("owner: ${BRIX_OUTBOX_RELAY_OWNER:enterprise-shell}")
            .contains("persistence:")
            .contains("enabled: ${BRIX_OUTBOX_RELAY_PERSISTENCE_ENABLED:true}")
            .contains("outbox: ${BRIX_OUTBOX_RELAY_RETENTION_OUTBOX:14d}")
            .contains("inbox: ${BRIX_OUTBOX_RELAY_RETENTION_INBOX:30d}")
            .contains("min-insync-replicas: ${BRIX_INFRA_KAFKA_EVENTS_MIN_INSYNC_REPLICAS:1}")
            .contains("publish-timeout-ms: ${BRIX_INFRA_KAFKA_OUTBOX_PUBLISH_TIMEOUT_MS:30000}")
            .contains("setup-base-url: ${BRIX_IDENTITY_PROVIDER_ISSUER:}/auth/platform/setup")
            .contains("invite-base-url: ${BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL:${BRIX_IDENTITY_PROVIDER_ISSUER:}/auth/invitation}")
            .contains("setup-base-url: ${BRIX_TENANT_FIRST_OWNER_SETUP_BASE_URL:${BRIX_IDENTITY_PROVIDER_ISSUER:}/auth/setup}")
            .doesNotContain("/platform/first-owner")
            .contains("include: readinessState,runtimeShellReadiness");
        assertThat(autoConfiguration)
            .contains("RuntimeShellFatalAction")
            .contains("System.exit(properties.getFatalExitCode())")
            .doesNotContain("TenantPlugin")
            .doesNotContain("TenantManagementService")
            .doesNotContain("Repository");
    }

    @Test
    void dockerMailpitProfileUsesManagedNotificationProviderWithoutSecretOutput() throws IOException {
        String compose = read(STANDALONE_DIR.resolve("docker-compose.yml"));
        String mailpit = read(STANDALONE_DIR.resolve("docker-compose.dev-smtp.yml"));

        assertThat(compose)
            .contains("BRIX_PLATFORM_NOTIFICATION_ENABLED")
            // Without them the first administrator's setup link would lead nowhere.
            .contains("BRIX_IDENTITY_PROVIDER_ENABLED=${BRIX_IDENTITY_PROVIDER_ENABLED:-true}")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER=${BRIX_IDENTITY_PROVIDER_ISSUER:?")
            .contains("BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL")
            .contains("BRIX_OUTBOX_RELAY_ENABLED")
            .contains("BRIX_OUTBOX_RELAY_OWNER")
            .contains("BRIX_OUTBOX_RELAY_PERSISTENCE_ENABLED")
            .contains("BRIX_INFRA_EMAIL_SMTP_ENABLED")
            .contains("BRIX_INFRA_EMAIL_SMTP_FROM")
            .contains("BRIX_INFRA_EMAIL_SMTP_TLS_ENABLED")
            .contains("BRIX_INFRA_EMAIL_SMTP_CERTIFICATE_HOSTNAME_VALIDATION");
        assertThat(mailpit)
            .contains("SPRING_MAIL_HOST: mailpit")
            .contains("BRIX_INFRA_EMAIL_SMTP_FROM")
            .contains("SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE: \"false\"")
            .doesNotContain("BRIX_INFRA_EMAIL_SMTP_TLS_ENABLED: \"false\"")
            .doesNotContain("BRIX_INFRA_EMAIL_SMTP_CERTIFICATE_HOSTNAME_VALIDATION: \"false\"");
    }

    /**
     * The host takes a caller's address from the proxies it names, so each of them has to add the address it sees, and
     * nobody else may come from theirs: a call that comes in over IPv6 has the gateway's address, as a proxy on the
     * Docker host has (standard-link plan point 45c-5, D290). The host's port is for that proxy only, which receives a
     * whole request first: many slow callers would keep all request threads otherwise (item 5 of 22, D401).
     */
    @Test
    void proxiesInFrontOfTheHostAreNamedAndNameTheirCallers() throws IOException {
        Path host = MODULE_DIR.resolve("../host-shell-standalone").normalize();
        assertThat(read(host.resolve("src/main/resources/application.yml")))
            .contains("trusted-proxies: ${BRIX_RUNTIME_SHELL_TRUSTED_PROXIES:}");
        assertThat(read(host.resolve("docker-compose.yml")))
            .contains("- BRIX_RUNTIME_SHELL_TRUSTED_PROXIES=${BRIX_RUNTIME_SHELL_TRUSTED_PROXIES:-}");
        String devServer = read(MODULE_DIR.resolve("../host-shell-standalone-web/rspack.config.mjs").normalize());
        assertThat(devServer.split("target: backendUrl,", -1)).hasSameSizeAs(devServer.split("xfwd: true,", -1));
    }

    /**
     * Nobody reaches the host past the proxy, which receives a whole request before it passes it on: this machine only
     * reaches the host's port and the dev server, which passes requests on as they come (standard-link plan §10.338).
     */
    @Test
    void onlyThisMachineReachesTheHostAndTheDevServer() throws IOException {
        try (Stream<Path> files = Files.list(STANDALONE_DIR)) {
            List<Path> composes = files.filter(file -> file.getFileName().toString().matches("docker-compose.*\\.ya?ml"))
                .toList();
            assertThat(composes).contains(STANDALONE_DIR.resolve("docker-compose.yml"));
            for (Path compose : composes) {
                Map<String, Map<String, Map<String, Object>>> file = new Yaml().load(read(compose));
                Map<String, Object> host = file.get("services").getOrDefault("host-shell", Map.of());
                assertThat(host).as(compose.toString()).doesNotContainKey("network_mode");
                assertThat(host.get("ports")).as(compose.toString()).isEqualTo(
                    compose.endsWith("docker-compose.yml") ? List.of("127.0.0.1:8081:8081") : null);
            }
        }
        assertThat(read(MODULE_DIR.resolve("../host-shell-standalone-web/rspack.config.mjs").normalize()))
            .contains("host: process.env.VITE_HOST || '127.0.0.1',");
    }

    @Test
    void remoteDeployScriptsUseSingleRedactedE2EPath() throws IOException {
        String first = read(REMOTE_DEPLOY_DIR.resolve("_full_admin_test.sh"));
        String second = read(REMOTE_DEPLOY_DIR.resolve("_full_admin_test2.sh"));
        String e2e = read(REMOTE_DEPLOY_DIR.resolve("bootstrap-e2e.sh"));
        String wait = read(REMOTE_DEPLOY_DIR.resolve("_wait_and_check.sh"));

        assertThat(first).contains("bootstrap-e2e.sh");
        assertThat(second).contains("bootstrap-e2e.sh");
        assertThat(e2e)
            .contains("redact()")
            .contains("wait_for_readiness")
            .contains("mailpitSetupMailArrived=true")
            .contains("$BASE/bff/bootstrap/session")
            .doesNotContain("/api/platform/bootstrap/session")
            .doesNotContain("inviteBaseUrl")
            .doesNotContain("echo \"$setup_token\"")
            .doesNotContain("echo \"$csrf_token\"")
            .doesNotContain("cat \"$COOKIES\"")
            .doesNotContain("SELECT id, email");
        assertThat(wait)
            .contains("redact()")
            .doesNotContain("SELECT id, email")
            .doesNotContain("SELECT id, identity_id");
    }

    @Test
    void dockerScriptsGenerateAndValidateSmtpAdapterEnvironment() throws IOException {
        Path scriptsDir = MODULE_DIR.resolve("../../../../scripts").normalize();
        String rebuild = read(scriptsDir.resolve("docker-rebuild.sh"));
        String start = read(scriptsDir.resolve("docker-start.sh"));
        String remoteDeploy = read(REMOTE_DEPLOY_DIR.resolve("deploy-to-remote.ps1"));
        String remoteStart = read(REMOTE_DEPLOY_DIR.resolve("remote-docker-start.ps1"));
        String remoteRebuild = read(REMOTE_DEPLOY_DIR.resolve("remote-docker-rebuild.ps1"));

        assertThat(rebuild)
            .contains("BRIX_OUTBOX_RELAY_ENABLED=true")
            .contains("Verifying canonical Outbox Relay reached host-shell container")
            .contains("BRIX_IDENTITY_PROVIDER_ENABLED=true")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER=http://localhost:3001")
            .contains("BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL points to a /platform/ page")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER is empty in .env")
            .doesNotContain("/platform/first-owner")
            .contains("BRIX_INFRA_EMAIL_SMTP_FROM=platform-admin@brix.local")
            .contains("SPRING_MAIL_HOST is set but BRIX_INFRA_EMAIL_SMTP_FROM is empty");
        assertThat(start)
            .contains("Verifying canonical Outbox Relay reached host-shell container")
            .contains("BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL points to a /platform/ page")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER is empty in .env")
            .contains("SPRING_MAIL_HOST is set but BRIX_INFRA_EMAIL_SMTP_FROM is empty");
        assertThat(remoteDeploy)
            .contains("\"BRIX_IDENTITY_PROVIDER_ISSUER\"")
            .contains("\"BRIX_INFRA_EMAIL_SMTP_FROM\"")
            .contains("BRIX_IDENTITY_PROVIDER_ENABLED=true")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER=http://localhost:3001")
            .contains("BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL points to a /platform/ page")
            .doesNotContain("/platform/first-owner")
            .contains("BRIX_INFRA_EMAIL_SMTP_FROM=platform-admin@brix.local");
        assertThat(remoteStart)
            .contains("BRIX_INFRA_EMAIL_SMTP_FROM")
            .contains("BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL points to a /platform/ page")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER is empty in the remote .env")
            .contains("SPRING_MAIL_HOST is set but BRIX_INFRA_EMAIL_SMTP_FROM is empty");
        assertThat(remoteRebuild)
            .contains("BRIX_INFRA_EMAIL_SMTP_FROM")
            .contains("BRIX_TENANT_FIRST_OWNER_INVITE_BASE_URL points to a /platform/ page")
            .contains("BRIX_IDENTITY_PROVIDER_ISSUER is empty in the remote .env")
            .contains("SPRING_MAIL_HOST is set but BRIX_INFRA_EMAIL_SMTP_FROM is empty");
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path);
    }
}
