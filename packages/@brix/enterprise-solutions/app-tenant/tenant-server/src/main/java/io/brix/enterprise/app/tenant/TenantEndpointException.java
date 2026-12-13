/*
 * Copyright 2026 Brix Platform Authors
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.tenant;

import java.util.Map;

import io.runtime.sdk.error.BrixException;
import io.runtime.sdk.error.ErrorCategory;
import io.runtime.sdk.error.ErrorCode;

/**
 * An expected failure of a tenant plugin endpoint, answered with its category's status and its code (root
 * BRX-RS-MANIFEST-021, ERROR-012, ERROR-018, ERROR-019). Each code is the plugin id and the old code's reason in
 * lowercase, as {@code platform-tenant.tenant_not_found} is; its category gives it the status the old code had
 * (standard-link queue item 39, 39e, D263, D265).
 */
final class TenantEndpointException extends BrixException {

    private static final long serialVersionUID = 1L;

    /** The endpoints' stable codes. */
    enum Code implements ErrorCode {

        /** A tenant is created without a request body. */
        TENANT_REQUEST_REQUIRED("brix-app-tenant.tenant_request_required", ErrorCategory.INVALID),
        /** The request body is not a tenant create request, or the tenant service refuses what it names. */
        TENANT_REQUEST_INVALID("brix-app-tenant.tenant_request_invalid", ErrorCategory.INVALID),
        /** A path variable that names a tenant id is not a number. */
        TENANT_PATH_INVALID("brix-app-tenant.tenant_path_invalid", ErrorCategory.INVALID),
        /** A path variable is missing or blank. */
        TENANT_PATH_REQUIRED("brix-app-tenant.tenant_path_required", ErrorCategory.INVALID),
        /** No tenant has the id or code the request names. */
        TENANT_NOT_FOUND("brix-app-tenant.tenant_not_found", ErrorCategory.NOT_FOUND),
        /** A tenant with the requested code exists already. */
        TENANT_ALREADY_EXISTS("brix-app-tenant.tenant_already_exists", ErrorCategory.CONFLICT);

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

    TenantEndpointException(Code code) {
        this(code, null);
    }

    /**
     * Creates the failure.
     *
     * @param code the stable code
     * @param cause what refused the request, kept for the log and never answered (root BRX-RS-ERROR-013)
     */
    TenantEndpointException(Code code, Throwable cause) {
        super(code, Map.of(), cause);
    }

    /**
     * Returns the code.
     *
     * @return the stable code
     */
    Code code() {
        return (Code) errorCode();
    }
}
