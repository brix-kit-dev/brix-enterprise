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
import java.net.URL;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The host carries only plugins of the current contract: a plugin has {@code META-INF/brix/plugin-manifest.yaml} and a
 * {@code BrixPlugin} provider, and nothing else makes it one (root BRX-RS-MANIFEST-001). The plugins of the older model
 * came as Spring auto-configurations with controllers and repositories of their own and described themselves in
 * {@code META-INF/plugin-manifest.json}, which no check of the runtime reads; they were retired on 2026-12-19
 * (standard-link plan §11.1, convergence list).
 */
class HostPluginsTest {

    @Test
    void theHostCarriesNoPluginOfTheOlderModel() throws IOException {
        List<URL> olderManifests = Collections.list(
            HostPluginsTest.class.getClassLoader().getResources("META-INF/plugin-manifest.json"));

        assertThat(olderManifests).isEmpty();
    }
}
