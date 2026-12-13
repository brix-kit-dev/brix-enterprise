/*
 * Copyright 2026 Brix Platform Authors
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import io.brix.enterprise.app.tenant.exception.TenantRecordNotFoundException;
import io.runtime.sdk.error.BrixException;
import io.runtime.sdk.error.ErrorCategory;

/**
 * The tenant plugin's failures (standard-link queue item 39, 39e, D265): each code declares its category, so the
 * runtime answers with the category's status, the status the old code had: {@code TENANT_REQUEST_REQUIRED},
 * {@code TENANT_REQUEST_INVALID}, {@code TENANT_PATH_INVALID} and {@code TENANT_PATH_REQUIRED} 400,
 * {@code TENANT_NOT_FOUND} 404 and {@code TENANT_ALREADY_EXISTS} 409.
 */
class TenantEndpointExceptionTest {

    @Test
    void eachCodeDeclaresItsCategory() {
        Map<String, ErrorCategory> expected = new LinkedHashMap<>();
        expected.put("brix-app-tenant.tenant_request_required", ErrorCategory.INVALID);
        expected.put("brix-app-tenant.tenant_request_invalid", ErrorCategory.INVALID);
        expected.put("brix-app-tenant.tenant_path_invalid", ErrorCategory.INVALID);
        expected.put("brix-app-tenant.tenant_path_required", ErrorCategory.INVALID);
        expected.put("brix-app-tenant.tenant_not_found", ErrorCategory.NOT_FOUND);
        expected.put("brix-app-tenant.tenant_already_exists", ErrorCategory.CONFLICT);

        Map<String, ErrorCategory> declared = Arrays.stream(TenantEndpointException.Code.values())
            .collect(Collectors.toMap(TenantEndpointException.Code::wireCode, TenantEndpointException.Code::category,
                (first, second) -> first, LinkedHashMap::new));

        assertEquals(expected, declared);
    }

    @Test
    void eachCodeIsThePluginIdWithTheOldCodeInLowerCase() {
        // D263, D265: {module id}.{reason}; the constant keeps the old code's name, as platform-tenant's codes do.
        for (TenantEndpointException.Code code : TenantEndpointException.Code.values()) {
            assertEquals("brix-app-tenant." + code.name().toLowerCase(Locale.ROOT), code.wireCode(), code.name());
            assertTrue(code.wireCode().matches("[a-z][a-z0-9_.-]{0,63}"), code.wireCode());
        }
    }

    @Test
    void itCarriesOnlyItsCodeAndItsCause() {
        // Root BRX-RS-ERROR-013: no message of its own; the cause stays for the log and is never answered.
        TenantRecordNotFoundException cause = new TenantRecordNotFoundException("id=42");
        TenantEndpointException failure = new TenantEndpointException(
            TenantEndpointException.Code.TENANT_NOT_FOUND, cause);

        assertTrue(failure instanceof BrixException);
        assertSame(TenantEndpointException.Code.TENANT_NOT_FOUND, failure.code());
        assertSame(failure.code(), failure.errorCode());
        assertEquals("brix-app-tenant.tenant_not_found", failure.getMessage());
        assertEquals(Map.of(), failure.safeParameters());
        assertSame(cause, failure.getCause());

        assertNull(new TenantEndpointException(TenantEndpointException.Code.TENANT_PATH_REQUIRED).getCause());
    }
}
