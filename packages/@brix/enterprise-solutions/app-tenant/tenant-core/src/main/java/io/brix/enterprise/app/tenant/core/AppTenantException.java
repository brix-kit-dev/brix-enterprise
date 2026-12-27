package io.brix.enterprise.app.tenant.core;

import java.util.Map;

import io.runtime.sdk.error.BrixException;
import io.runtime.sdk.error.ErrorCategory;
import io.runtime.sdk.error.ErrorCode;

/**
 * A request app-tenant expects and refuses (root BRX-RS-MANIFEST-022). Each code names its category, and the runtime
 * answers with the category's status.
 */
public final class AppTenantException extends BrixException {

    private static final long serialVersionUID = 1L;

    /** app-tenant's stable codes. */
    public enum Code implements ErrorCode {
        /** The caller's tenant has no organization profile yet: an update that names version 0 makes it. */
        PROFILE_NOT_FOUND("app-tenant.profile_not_found", ErrorCategory.NOT_FOUND),
        /** The contact named is no active member of the caller's tenant. */
        CONTACT_NOT_ACTIVE("app-tenant.contact_not_active", ErrorCategory.INVALID),
        /** The profile has another version than the one the request was made for: read it again. */
        PROFILE_CHANGED("app-tenant.profile_changed", ErrorCategory.CONFLICT);

        private final String wireCode;
        private final ErrorCategory category;

        Code(String wireCode, ErrorCategory category) {
            this.wireCode = wireCode;
            this.category = category;
        }

        @Override
        public String wireCode() {
            return wireCode;
        }

        @Override
        public ErrorCategory category() {
            return category;
        }
    }

    AppTenantException(Code code) {
        this(code, null);
    }

    /** {@code cause} is what failed underneath: the platform looks there for what the database did. */
    AppTenantException(Code code, Throwable cause) {
        super(code, Map.of(), cause);
    }
}
