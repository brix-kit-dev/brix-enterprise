/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 *
 * This software is proprietary to Brix Platform and is protected by
 * copyright laws and international treaty provisions. Unauthorized
 * reproduction or distribution of this software, or any portion of it,
 * may result in severe civil and criminal penalties.
 *
 * Commercial use requires a valid Brix Enterprise license.
 * See LICENSE-ENTERPRISE for terms and conditions.
 */
package io.brix.enterprise.host.standalone;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.ClassUtils;

/**
 * What the host must have to start (standard-link plan §11.1, convergence list point 45v-7). Each of these has an
 * implementation of its own on the class path; until 2026-12-23 two more passed because stand-ins that did nothing took
 * their names. The runtime does not start a host without one of them, nor a plugin whose manifest requires a capability
 * the host does not have (root BRX-RS-BOOT-003, BOOT-004, RESILIENCE-005).
 */
class HostCapabilitiesTest {

    private static final String REQUIRED = "brix.capability.required[";

    @Test
    void theHostRequiresTheseCapabilities() throws IOException {
        List<Object> required = new ArrayList<>();
        for (PropertySource<?> document : new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"))) {
            for (String name : ((EnumerablePropertySource<?>) document).getPropertyNames()) {
                if (name.startsWith(REQUIRED)) {
                    required.add(document.getProperty(name));
                }
            }
        }

        assertThat(required).containsExactlyInAnyOrder(
            "io.runtime.sdk.capability.StateStoreCapability",
            "io.runtime.sdk.capability.AuthCapability",
            "io.brix.platform.tenant.internal.TenantAdministration",
            "io.brix.platform.identity.internal.PlatformBootstrapAdministration",
            "io.brix.platform.identity.internal.PlatformIdentityAdministration",
            "io.brix.platform.audit.internal.PlatformAuditAdministration",
            "io.runtime.sdk.capability.IdGeneratorCapability");
    }

    @Test
    void nothingStandsInForACapabilityTheHostDoesNotHave() {
        assertThat(ClassUtils.isPresent("io.infra.adapter.fallback.FallbackCapabilitiesAutoConfiguration", null))
            .isFalse();
    }
}
