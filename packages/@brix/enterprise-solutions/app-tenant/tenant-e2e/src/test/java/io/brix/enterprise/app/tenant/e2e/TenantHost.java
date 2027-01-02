package io.brix.enterprise.app.tenant.e2e;

import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import io.runtime.sdk.capability.AuthCapability;
import io.runtime.sdk.capability.AuthenticatedPrincipal;
import io.runtime.sdk.capability.FirstOwnerInviteeIdentitySetupCapability;
import io.runtime.sdk.capability.JwtIssuerCapability.AuthenticationContext;
import io.runtime.sdk.capability.NotificationCapability;
import io.runtime.sdk.capability.NotificationRequest;

/**
 * A host of app-tenant with the platform's tenant and audit owners: auto-configurations and properties only. Its three
 * beans stand for what a real host takes from its identity provider, from platform-identity and from
 * platform-notification: who signed the request, which the request names itself here, the email address of an identity,
 * and the mail, which is kept instead of sent.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
class TenantHost {

    /**
     * Who signed the request: {@code identity:<id>} or {@code <role>:<tenant>:<member>}, who has just proved who they
     * are, or {@code <role>:<tenant>:<member>:<for how long that has been true>}; without it, nobody.
     */
    static final String CALLER_HEADER = "X-Test-Caller";

    /** The mails that the host was asked to send. */
    static final List<NotificationRequest> MAILS = new CopyOnWriteArrayList<>();

    private static final Pattern EMAIL = Pattern.compile("identity-(\\d+)@example\\.test");

    static String emailOf(long identityId) {
        return "identity-" + identityId + "@example.test";
    }

    @Bean
    AuthCapability callers() {
        return new Callers();
    }

    @Bean
    FirstOwnerInviteeIdentitySetupCapability identities() {
        return new FirstOwnerInviteeIdentitySetupCapability() {
            @Override
            public boolean sendSetupIfRequired(Long tenantId, String inviteeEmail, String platformOperatorRef,
                    String locale) {
                return false;
            }

            @Override
            public String requireIdentityEmail(Long identityId) {
                return emailOf(identityId);
            }

            @Override
            public String requireActiveIdentityEmail(Long identityId) {
                return emailOf(identityId);
            }

            @Override
            public Optional<Long> findIdentityId(String email) {
                return Optional.of(EMAIL.matcher(email)).filter(Matcher::matches)
                    .map(address -> Long.valueOf(address.group(1)));
            }
        };
    }

    @Bean
    NotificationCapability mails() {
        return MAILS::add;
    }

    private static final class Callers implements AuthCapability {

        @Override
        public Principal getCurrentPrincipal() {
            return caller();
        }

        @Override
        public String getTenantId() {
            Caller caller = caller();
            return caller == null ? null : caller.getTenantId();
        }

        private static Caller caller() {
            String header = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getHeader(CALLER_HEADER) : null;
            if (header == null) {
                return null;
            }
            String[] parts = header.split(":");
            if (parts.length == 2) {
                return new Caller(parts[1], null, null, null);
            }
            Duration age = parts.length == 4 ? Duration.parse(parts[3]) : Duration.ZERO;
            return new Caller(parts[2], parts[1], parts[0], Instant.now().minus(age));
        }
    }

    /**
     * The bearer of an actor access token, a member in their tenant; or of the identity token a login transaction
     * accepts an invitation with, an identity in none.
     */
    private record Caller(String getUserId, String getTenantId, String getTenantRoleType, Instant getAuthTime)
            implements AuthenticatedPrincipal {

        private boolean aMember() {
            return getTenantId != null;
        }

        @Override
        public String getTenantRefId() {
            return aMember() ? getUserId : null;
        }

        @Override
        public String getName() {
            return getUserId;
        }

        @Override
        public String getEmail() {
            return null;
        }

        @Override
        public String getTokenRole() {
            // An identity token names no role, and the host's token filter reports none (convergence list point 45m-1).
            return aMember() ? "actor" : null;
        }

        @Override
        public String getTokenType() {
            return aMember() ? "access" : "identity";
        }

        @Override
        public String getTokenScope() {
            return aMember() ? "actor" : "identity";
        }

        @Override
        public String getAcr() {
            return aMember() ? AuthenticationContext.TWO_FACTORS : null;
        }

        @Override
        public Set<String> getAllowedActions() {
            return aMember() ? Set.of() : Set.of("first_owner_accept");
        }
    }
}
