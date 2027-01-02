package io.brix.enterprise.app.tenant.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import io.brix.platform.tenant.security.SecretHashing;
import io.runtime.orchestrator.bootstrap.RuntimeShellBootstrap;
import io.runtime.sdk.capability.NotificationRequest;

/**
 * The standard message link in one business plugin, end to end, on PostgreSQL and Kafka: somebody accepts the invitation
 * to a new tenant over HTTP; platform-tenant writes {@code TenantFirstOwnerAccepted} into its outbox with the new owner;
 * the relay publishes it to Kafka; app-tenant opens the tenant's organization profile with the event's receipt in its
 * inbox; the tenant's people read and change the profile over HTTP, where platform-tenant's typed query says who may be
 * the contact; and each change leaves as {@code TenantOrganizationProfileChanged} through app-tenant's outbox.
 */
@ExtendWith(AppTenantEndToEndTest.InfrastructureOutlivesTheHost.class)
@SpringBootTest(classes = TenantHost.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.jpa.open-in-view=false",
    // As in the enterprise host: the platform runs each owner's migrations from its manifest, not Spring Boot all at once.
    "spring.flyway.enabled=false",
    "brix.capability.required[0]=io.runtime.sdk.capability.IdGeneratorCapability",
    "brix.capability.required[1]=io.brix.platform.tenant.internal.TenantAdministration",
    "brix.capability.required[2]=io.brix.platform.audit.internal.PlatformAuditAdministration",
    "brix.runtime-shell.required-plugins[0]=platform-audit",
    "brix.runtime-shell.required-plugins[1]=platform-tenant",
    "brix.runtime-shell.required-plugins[2]=app-tenant",
    "brix.outbox.relay.enabled=true",
    "brix.outbox.relay.persistence.enabled=true",
    "brix.outbox.relay.owner=tenant-e2e",
    "brix.outbox.relay.transport=kafka",
    "brix.outbox.relay.poll-delay=100ms",
    "brix.outbox.relay.retry-backoff-base=200ms",
    "brix.outbox.relay.retry-jitter-max=50ms",
    "brix.infra.kafka.outbox.publish-timeout-ms=10000",
    "brix.infra.kafka.events.partitions=12",
    "brix.tenant.first-owner-invitation.invite-base-url=https://id.example.test/auth/invitation",
    "brix.query.max-deadline=5s"
})
@EnabledIfEnvironmentVariable(named = "BRIX_P0_POSTGRES_URL", matches = ".+",
    disabledReason = "needs a throwaway PostgreSQL in BRIX_P0_POSTGRES_URL, _USER and _PASSWORD")
@DirtiesContext
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AppTenantEndToEndTest {

    private static final String PROFILE = "/api/app-tenant/organization-profile";
    private static final String MEMBERS = "/api/tenant/members";
    private static final String INVITATIONS = "/api/tenant/member-invitations";
    private static final Duration WAIT = Duration.ofSeconds(60);
    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final TenantInfrastructure INFRASTRUCTURE = new TenantInfrastructure();

    @LocalServerPort
    private int port;

    @Autowired
    private RuntimeShellBootstrap runtime;

    @Autowired
    private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void startInfrastructure(DynamicPropertyRegistry registry) throws SQLException {
        INFRASTRUCTURE.start();
        INFRASTRUCTURE.register(registry);
    }

    @BeforeAll
    void startHost() throws Exception {
        runtime.start().readyFuture().toCompletableFuture().get(WAIT.toSeconds(), TimeUnit.SECONDS);
        jdbc.update("UPDATE sys_installation_quota SET quota = 10");
    }

    @Test
    void theFirstOwnerOfATenantIsItsContactAndEachChangeLeavesAsAnEvent() throws Exception {
        // The plugin's own migration makes its business table only; the platform makes the messaging tables.
        assertEquals(List.of("app_tenant_endpoint_idempotency", "app_tenant_inbox", "app_tenant_organization_profile",
            "app_tenant_outbox"), jdbc.queryForList("SELECT table_name FROM information_schema.tables"
                + " WHERE table_schema = ? AND table_name LIKE 'app_tenant_%' ORDER BY table_name", String.class,
                INFRASTRUCTURE.schema()));

        String owner = firstOwnerOf(42L);
        JsonNode opened = answer(200, get("OWNER:42:" + owner));
        assertEquals(Map.of("contactMemberId", owner, "introduction", "", "version", 1),
            JSON.convertValue(opened, Map.class));
        assertEquals(1, count("SELECT count(*) FROM app_tenant_inbox WHERE handler_id = ? AND tenant_id = ?"
            + " AND status = 'PROCESSED'", "app-tenant.organization-profile.open.v1", 42L));

        answer(200, put("OWNER:42:" + owner, Map.of("contactMemberId", owner, "introduction", "A clinic",
            "version", 1)));

        // Both changes, in the tenant's order, with ids and the version only: the text stays in the plugin.
        List<String> sent = new ArrayList<>();
        try (KafkaConsumer<String, String> events =
                INFRASTRUCTURE.eventsFromTheStart("TenantOrganizationProfileChanged")) {
            await("both changes of tenant 42 are on the topic", () -> {
                TenantInfrastructure.poll(events, sent);
                return sent.stream().filter(value -> value.contains("tenant.42")).count() >= 2;
            });
        }
        List<JsonNode> envelopes = sent.stream().filter(value -> value.contains("tenant.42")).map(JSON::readTree)
            .toList();
        assertEquals(List.of(1L, 2L), envelopes.stream()
            .map(envelope -> envelope.get("payload").get("version").asLong()).toList());
        JsonNode changed = envelopes.get(1);
        assertEquals(Map.of("tenantId", 42, "contactMemberId", Long.parseLong(owner), "version", 2),
            JSON.convertValue(changed.get("payload"), Map.class));
        assertEquals("app-tenant", changed.get("producerPluginId").asString(), changed.toString());
        assertEquals("TENANT", changed.get("scope").asString(), changed.toString());
        assertEquals("STANDARD", changed.get("reliability").asString(), changed.toString());
        await("the relay marked both as published", () -> count(
            "SELECT count(*) FROM app_tenant_outbox WHERE tenant_id = 42 AND status = 'PUBLISHED'") == 2);
    }

    @Test
    void aRepeatedChangeGetsItsFirstAnswerAndAStaleOneIsRefused() throws Exception {
        String owner = firstOwnerOf(44L);
        Map<String, Object> change = Map.of("contactMemberId", owner, "introduction", "A pharmacy", "version", 1);
        String key = UUID.randomUUID().toString();

        JsonNode first = answer(200, put("OWNER:44:" + owner, change, key));
        assertEquals(Map.of("contactMemberId", owner, "introduction", "A pharmacy", "version", 2),
            JSON.convertValue(first, Map.class));
        assertEquals(first, answer(200, put("OWNER:44:" + owner, change, key)));

        refused(409, "app-tenant.profile_changed", put("OWNER:44:" + owner, change));
        assertEquals(first, answer(200, get("OWNER:44:" + owner)));
        assertEquals(2, count("SELECT count(*) FROM app_tenant_outbox WHERE tenant_id = 44"));
    }

    @Test
    void onlyOwnersAndAdministratorsChangeAProfileAndOnlyActiveMembersAreItsContact() throws Exception {
        String owner = firstOwnerOf(45L);
        String stranger = firstOwnerOf(46L);
        jdbc.update("INSERT INTO sys_tenant_member (id, tenant_id, identity_id, member_type, status)"
            + " VALUES (4501, 45, 4501, 'MEMBER', 'ACTIVE')");

        answer(200, get("MEMBER:45:4501"));
        refused(403, "endpoint.permission_denied", put("MEMBER:45:4501", contact("4501", 1)));
        refused(401, "endpoint.authentication_required", get(null));

        // A member of another tenant and nobody: the caller learns no difference.
        for (String noContact : List.of(stranger, "1", "9999999999999999999")) {
            refused(400, "app-tenant.contact_not_active", put("ADMIN:45:" + owner, contact(noContact, 1)));
        }
        assertEquals("4501", answer(200, put("ADMIN:45:" + owner, contact("4501", 1))).get("contactMemberId")
            .asString());

        // Tenant 46 saw none of it.
        assertEquals(Map.of("contactMemberId", stranger, "introduction", "", "version", 1),
            JSON.convertValue(answer(200, get("OWNER:46:" + stranger)), Map.class));
    }

    @Test
    void aTenantFromBeforeThePluginHasNoProfileUntilSomebodyWritesOne() throws Exception {
        tenantWithoutProfile(47L, 4701L);

        refused(404, "app-tenant.profile_not_found", get("OWNER:47:4701"));

        assertEquals(1, answer(200, put("OWNER:47:4701", contact("4701", 0))).get("version").asInt());
    }

    /** Multi-tenant §9.8.2, from the request to the rows: who asks decides which members platform-tenant's query reads. */
    @Test
    void anOwnerListsEverybodyInTheTenantAndAPlainMemberOnlyThemselves() throws Exception {
        tenantWithoutProfile(50L, 5001L);
        tenantWithoutProfile(51L, 5101L);
        jdbc.update("INSERT INTO sys_tenant_member (id, tenant_id, identity_id, member_type, status)"
            + " VALUES (5002, 50, 5002, 'MEMBER', 'ACTIVE'), (5003, 50, 5003, 'MEMBER', 'DISABLED')");

        assertEquals("TENANT 5001 5002 of 3", members(get("OWNER:50:5001", MEMBERS + "?size=2")));
        assertEquals("TENANT 5003 of 3", members(get("ADMIN:50:5001", MEMBERS + "?size=2&page=2")));
        // A full page of one is counted in the database.
        assertEquals("SELF 5002 of 1", members(get("MEMBER:50:5002", MEMBERS + "?size=1")));
        assertEquals("SELF of 1", members(get("MEMBER:50:5002", MEMBERS + "?size=1&page=2")));
        // The tenant is the one of the caller's token, whatever a header of the request says.
        HttpRequest forged = HttpRequest.newBuilder(request("GET", MEMBERS, "OWNER:50:5001", null, null),
            (name, value) -> true).header("X-Tenant-Id", "51").build();
        assertEquals("TENANT 5001 5002 5003 of 3", members(HTTP.send(forged, HttpResponse.BodyHandlers.ofString())));
    }

    /** Multi-tenant §5.5, §5.7, §9.8.2, from the request to the mail: an invitation of a tenant's own staff. */
    @Test
    void theStaffInvitesSendsAgainAndTakesBackAndEachLinkIsInOneMailAlone() throws Exception {
        tenantWithoutProfile(52L, 5201L);
        tenantWithoutProfile(53L, 5301L);
        jdbc.update("INSERT INTO sys_tenant_member (id, tenant_id, identity_id, member_type, status)"
            + " VALUES (5202, 52, 5202, 'ADMIN', 'ACTIVE'), (5203, 52, 5203, 'MEMBER', 'ACTIVE')");
        Map<String, Object> colleague = Map.of("email", "colleague@example.test", "role", "MEMBER");
        String key = UUID.randomUUID().toString();

        JsonNode sent = answer(200, send("POST", INVITATIONS, "ADMIN:52:5202", colleague, key));
        assertEquals(sent, answer(200, send("POST", INVITATIONS, "ADMIN:52:5202", colleague, key)));
        String first = onlyTokenSentTo("colleague@example.test");
        assertFalse(sent.toString().contains(first), "the link is in the mail alone");

        String one = INVITATIONS + "/" + sent.get("invitationId").asString();
        refused(403, "endpoint.permission_denied", send("POST", INVITATIONS, "MEMBER:52:5203", colleague, newKey()));
        // Root BRX-RS-SECURITY-015: only for somebody who has proved within the last 15 minutes who they are.
        refused(401, "auth.step_up_required",
            send("POST", INVITATIONS, "ADMIN:52:5202:PT16M", colleague, newKey()));
        refused(403, "platform-tenant.owner_only", send("POST", INVITATIONS, "ADMIN:52:5202",
            Map.of("email", "chief@example.test", "role", "OWNER"), newKey()));
        refused(409, "platform-tenant.member_invitation_exists",
            send("POST", INVITATIONS, "OWNER:52:5201", colleague, newKey()));
        refused(409, "platform-tenant.already_member", send("POST", INVITATIONS, "ADMIN:52:5202",
            Map.of("email", TenantHost.emailOf(5203), "role", "MEMBER"), newKey()));
        String ofAnotherTenant = "OWNER:53:5301";
        refused(404, "platform-tenant.member_invitation_not_found",
            send("POST", one + "/resend", ofAnotherTenant, null, newKey()));
        refused(404, "platform-tenant.member_invitation_not_found",
            send("DELETE", one, ofAnotherTenant, null, newKey()));
        refused(409, "platform-tenant.first_owner_invitation_email_mismatch", accept(5204L, first, newKey()));
        assertEquals(List.of(), TenantHost.MAILS, "none of these sends a mail");

        answer(200, send("POST", one + "/resend", "OWNER:52:5201", null, newKey()));
        String second = onlyTokenSentTo("colleague@example.test");
        assertEquals(SecretHashing.sha256Base64Url(second), jdbc.queryForObject(
            "SELECT token_hash FROM sys_tenant_invitation WHERE tenant_id = 52", String.class));
        assertEquals(1, invitations("OWNER:52:5201"));
        assertEquals(0, invitations("MEMBER:52:5203"), "a plain member does not even learn how many there are");

        HttpResponse<String> taken = send("DELETE", one, "ADMIN:52:5202", null, newKey());
        assertEquals("204 ", taken.statusCode() + " " + taken.body());
        assertEquals(0, invitations("OWNER:52:5201"));
        assertEquals(List.of("MEMBER_INVITED by 5202", "MEMBER_INVITATION_RESENT by 5201",
            "MEMBER_INVITATION_REVOKED by 5202"), jdbc.queryForList("SELECT action || ' by ' || actor_ref_id"
                + " FROM biz_tenant_audit_log WHERE tenant_id = 52 ORDER BY id", String.class));
        for (String kept : List.of("biz_tenant_audit_log", "platform_tenant_endpoint_idempotency")) {
            assertEquals(0, count("SELECT count(*) FROM " + kept
                + " AS kept WHERE kept::text LIKE ? OR kept::text LIKE ?",
                "%" + first + "%", "%" + second + "%"), kept);
        }
    }

    /** Multi-tenant §5.7, §6.4, BRX-TENANT-ENTRY-005: from the mail into the tenant, through the one acceptance entry. */
    @Test
    void whoIsInvitedAcceptsOnceAndIsInTheTenant() throws Exception {
        tenantWithoutProfile(55L, 5501L);
        String slots = jdbc.queryForObject("SELECT string_agg(q::text, ';') FROM sys_installation_quota q", String.class);
        answer(200, send("POST", INVITATIONS, "OWNER:55:5501",
            Map.of("email", TenantHost.emailOf(5502), "role", "ADMIN"), newKey()));
        String link = onlyTokenSentTo(TenantHost.emailOf(5502));
        String key = newKey();

        jdbc.update("UPDATE sys_tenant SET status = 'DISABLED' WHERE id = 55");
        refused(409, "platform-tenant.tenant_not_in_use", accept(5502L, link, key));
        jdbc.update("UPDATE sys_tenant SET status = 'ACTIVE' WHERE id = 55");
        // The hosted page sends one key for a link: a refusal must not stand in the way of a later try.
        JsonNode joined = answer(200, accept(5502L, link, key));
        assertEquals(joined, answer(200, accept(5502L, link, key)), "the same call gets the same answer");
        refused(409, "platform-tenant.first_owner_invitation_not_acceptable", accept(5502L, link, newKey()));

        String member = joined.get("memberId").asString();
        assertEquals("55 ACTIVE", joined.get("tenantId").asString() + " " + joined.get("tenantStatus").asString());
        assertEquals("TENANT 5501 " + member + " of 2", members(get("ADMIN:55:" + member, MEMBERS)));
        assertEquals(List.of("MEMBER_INVITED by 5501", "MEMBER_INVITATION_ACCEPTED by " + member), jdbc.queryForList(
            "SELECT action || ' by ' || actor_ref_id FROM biz_tenant_audit_log WHERE tenant_id = 55 ORDER BY id",
            String.class));
        assertEquals(slots, jdbc.queryForObject("SELECT string_agg(q::text, ';') FROM sys_installation_quota q",
            String.class), "a later member takes no slot of the installation");
        assertEquals(0, count("SELECT count(*) FROM platform_tenant_outbox WHERE tenant_id = 55"),
            "nobody hears of a first owner");
        assertEquals(0, count("SELECT count(*) FROM platform_tenant_endpoint_idempotency AS kept"
            + " WHERE kept::text LIKE ?", "%" + link + "%"));
    }

    private HttpResponse<String> accept(long identity, String token, String key) throws Exception {
        return send("POST", "/api/tenant/first-owner-invitations/accept", "identity:" + identity,
            Map.of("invitationToken", token), key);
    }

    /** The database takes one of two invitations of an address at once; the other call learns what it ran into. */
    @Test
    void whoInvitesAnAddressThatSomebodyElseIsInvitingIsToldSo() throws Exception {
        tenantWithoutProfile(54L, 5401L);
        try (Connection somebodyElse = Objects.requireNonNull(jdbc.getDataSource()).getConnection();
                Statement statement = somebodyElse.createStatement()) {
            somebodyElse.setAutoCommit(false);
            statement.execute("INSERT INTO sys_tenant_invitation (id, tenant_id, invitation_purpose, inviter_type,"
                + " invited_by_member_id, target_role, invitee_email, token_hash, expires_at) VALUES (5402, 54,"
                + " 'TENANT_MEMBER', 'TENANT_MEMBER', 5401, 'MEMBER', 'both@example.test', 'hash-5402',"
                + " now() + interval '1 day')");
            CompletableFuture<HttpResponse<String>> call = HTTP.sendAsync(
                request("POST", INVITATIONS, "OWNER:54:5401", Map.of("email", "both@example.test", "role", "MEMBER"),
                    newKey()), HttpResponse.BodyHandlers.ofString());
            await("the call waits for the other invitation", () -> count("SELECT count(*) FROM pg_stat_activity"
                + " WHERE wait_event_type = 'Lock' AND query LIKE '%sys_tenant_invitation%'") == 1);
            somebodyElse.commit();
            refused(409, "platform-tenant.member_invitation_exists", call.get(30, TimeUnit.SECONDS));
        }
        assertEquals(1, invitations("OWNER:54:5401"));
        assertEquals(List.of(), TenantHost.MAILS);
    }

    /** The token of the one mail that the host was asked to send since the last look. */
    private static String onlyTokenSentTo(String email) {
        List<NotificationRequest> mails = List.copyOf(TenantHost.MAILS);
        TenantHost.MAILS.clear();
        assertEquals(List.of(email), mails.stream().map(NotificationRequest::recipientEmail).toList());
        String link = mails.get(0).variables().get("inviteUrl");
        String page = "https://id.example.test/auth/invitation#token=";
        assertTrue(link.startsWith(page), link);
        return link.substring(page.length());
    }

    private int invitations(String caller) throws Exception {
        return answer(200, get(caller, INVITATIONS)).get("total").asInt();
    }

    private static String newKey() {
        return UUID.randomUUID().toString();
    }

    private static String members(HttpResponse<String> response) {
        JsonNode page = answer(200, response);
        StringBuilder line = new StringBuilder(page.get("scope").asString());
        page.get("items").forEach(member -> line.append(' ').append(member.get("memberId").asString()));
        return line.append(" of ").append(page.get("total").asInt()).toString();
    }

    /** Two calls that have read the same version and write at the same time: the database lets one of them through. */
    @Test
    void ofTwoChangesOfOneVersionAtOnceOneIsToldThatTheProfileChanged() throws Exception {
        String owner = firstOwnerOf(48L);
        oneOfTwoWins("OWNER:48:" + owner, contact(owner, 1),
            "SELECT id FROM app_tenant_organization_profile WHERE tenant_id = 48 FOR UPDATE");
        assertEquals(2, answer(200, get("OWNER:48:" + owner)).get("version").asInt());
        assertEquals(2, count("SELECT count(*) FROM app_tenant_outbox WHERE tenant_id = 48"));

        // Nobody has written the profile of tenant 49: both calls would make it.
        tenantWithoutProfile(49L, 4901L);
        oneOfTwoWins("OWNER:49:4901", contact("4901", 0), "INSERT INTO app_tenant_organization_profile"
            + " (id, tenant_id, contact_member_id, introduction, version, created_at, updated_at)"
            + " VALUES (1, 49, 4901, '', 1, now(), now())");
        assertEquals(1, answer(200, get("OWNER:49:4901")).get("version").asInt());
        assertEquals(1, count("SELECT count(*) FROM app_tenant_outbox WHERE tenant_id = 49"));
    }

    /** Sends the change twice while a transaction of the test holds the row both must write, so that both wait for it. */
    private void oneOfTwoWins(String caller, Map<String, Object> change, String lock) throws Exception {
        List<CompletableFuture<HttpResponse<String>>> calls = new ArrayList<>();
        try (Connection holder = Objects.requireNonNull(jdbc.getDataSource()).getConnection();
                Statement statement = holder.createStatement()) {
            holder.setAutoCommit(false);
            statement.execute(lock);
            for (int call = 0; call < 2; call++) {
                calls.add(HTTP.sendAsync(request("PUT", PROFILE, caller, change, UUID.randomUUID().toString()),
                    HttpResponse.BodyHandlers.ofString()));
            }
            await("both calls wait for the row", () -> count("SELECT count(*) FROM pg_stat_activity"
                + " WHERE wait_event_type = 'Lock' AND query LIKE '%app_tenant_organization_profile%'") == 2);
            holder.rollback();
        }
        HttpResponse<String> one = calls.get(0).get(30, TimeUnit.SECONDS);
        HttpResponse<String> other = calls.get(1).get(30, TimeUnit.SECONDS);
        answer(200, one.statusCode() == 200 ? one : other);
        refused(409, "app-tenant.profile_changed", one.statusCode() == 200 ? other : one);
    }

    /** Makes a tenant, has its first owner accept over HTTP and waits for the profile; returns the owner's member id. */
    private String firstOwnerOf(long tenantId) throws Exception {
        String token = "invitation-to-" + tenantId;
        jdbc.update("INSERT INTO sys_tenant (id, code, name) VALUES (?, ?, ?)", tenantId, "t" + tenantId,
            "Tenant " + tenantId);
        jdbc.update("INSERT INTO sys_tenant_invitation (id, tenant_id, platform_operator_ref, invitee_email, token_hash,"
            + " expires_at) VALUES (?, ?, 'operator-1', ?, ?, now() + interval '1 hour')", tenantId, tenantId,
            TenantHost.emailOf(tenantId), SecretHashing.sha256Base64Url(token));

        String owner = answer(200, accept(tenantId, token, newKey())).get("memberId").asString();

        await("app-tenant opened the profile of tenant " + tenantId, () -> count(
            "SELECT count(*) FROM app_tenant_organization_profile WHERE tenant_id = ?", tenantId) == 1);
        return owner;
    }

    /** A tenant of which the plugin has heard nothing, with its owner. */
    private void tenantWithoutProfile(long tenantId, long ownerId) {
        jdbc.update("INSERT INTO sys_tenant (id, code, name) VALUES (?, ?, ?)", tenantId, "t" + tenantId,
            "Tenant " + tenantId);
        jdbc.update("INSERT INTO sys_tenant_member (id, tenant_id, identity_id, member_type, status)"
            + " VALUES (?, ?, ?, 'OWNER', 'ACTIVE')", ownerId, tenantId, ownerId);
        jdbc.update("UPDATE sys_tenant SET status = 'ACTIVE' WHERE id = ?", tenantId);
    }

    private static Map<String, Object> contact(String memberId, long version) {
        return Map.of("contactMemberId", memberId, "introduction", "", "version", version);
    }

    private HttpResponse<String> get(String caller) throws Exception {
        return get(caller, PROFILE);
    }

    private HttpResponse<String> get(String caller, String path) throws Exception {
        return send("GET", path, caller, null, null);
    }

    private HttpResponse<String> put(String caller, Map<String, Object> profile) throws Exception {
        return put(caller, profile, UUID.randomUUID().toString());
    }

    private HttpResponse<String> put(String caller, Map<String, Object> profile, String key) throws Exception {
        return send("PUT", PROFILE, caller, profile, key);
    }

    private HttpResponse<String> send(String method, String path, String caller, Map<String, Object> body, String key)
            throws Exception {
        return HTTP.send(request(method, path, caller, body, key), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String method, String path, String caller, Map<String, Object> body, String key) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .timeout(Duration.ofSeconds(30))
            .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        if (caller != null) {
            request.header(TenantHost.CALLER_HEADER, caller);
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return request.build();
    }

    private static JsonNode answer(int status, HttpResponse<String> response) {
        assertEquals(status, response.statusCode(), response.body());
        return JSON.readTree(response.body());
    }

    private static void refused(int status, String code, HttpResponse<String> response) {
        assertEquals(code, answer(status, response).get("errorCode").asString(), response.body());
    }

    private int count(String sql, Object... arguments) {
        Integer count = jdbc.queryForObject(sql, Integer.class, arguments);
        return count == null ? 0 : count;
    }

    private static void await(String what, BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                fail("timed out waiting until " + what);
            }
            Thread.sleep(100);
        }
    }

    /**
     * Named before {@code @SpringBootTest}, so it ends after Spring's extension, which closes the host
     * ({@code @DirtiesContext}): a relay or a subscription that still runs would miss its tables and its broker.
     */
    static final class InfrastructureOutlivesTheHost implements AfterAllCallback {

        @Override
        public void afterAll(ExtensionContext context) throws SQLException {
            INFRASTRUCTURE.stop();
        }
    }
}
