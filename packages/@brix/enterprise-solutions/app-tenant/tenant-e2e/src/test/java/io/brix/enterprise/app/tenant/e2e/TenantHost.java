package io.brix.enterprise.app.tenant.e2e;

import java.security.Principal;
import java.util.Set;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import io.runtime.sdk.capability.AuthCapability;
import io.runtime.sdk.capability.AuthenticatedPrincipal;
import io.runtime.sdk.capability.DataScope;
import io.runtime.sdk.capability.FirstOwnerInviteeIdentitySetupCapability;

/**
 * A host of app-tenant with the platform's tenant and audit owners: auto-configurations and properties only. Its two
 * beans stand for what a real host takes from its identity provider and from platform-identity: who signed the request,
 * which the request names itself here, and the email address of an identity.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
class TenantHost {

    /** Who signed the request: {@code identity:<id>} or {@code <role>:<tenant>:<member>}; without it, nobody. */
    static final String CALLER_HEADER = "X-Test-Caller";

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
        };
    }

    private static final class Callers implements AuthCapability {

        @Override
        public Principal getCurrentPrincipal() {
            return caller();
        }

        @Override
        public boolean hasPermission(String permission) {
            return false;
        }

        @Override
        public boolean hasRole(String role) {
            return false;
        }

        @Override
        public Set<DataScope> getAuthorizedScopes() {
            return Set.of();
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
            return parts.length == 3 ? new Caller(parts[2], parts[1], parts[0]) : new Caller(parts[1], null, null);
        }
    }

    /**
     * The bearer of an actor access token, a member in their tenant; or of the identity token a login transaction
     * accepts an invitation with, an identity in none.
     */
    private record Caller(String getUserId, String getTenantId, String getTenantRoleType)
            implements AuthenticatedPrincipal {

        private boolean aMember() {
            return getTenantId != null;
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
        public Set<String> getAllowedActions() {
            return aMember() ? Set.of() : Set.of("first_owner_accept");
        }
    }
}
