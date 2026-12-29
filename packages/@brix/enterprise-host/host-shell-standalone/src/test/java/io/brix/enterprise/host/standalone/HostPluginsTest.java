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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;

import io.runtime.sdk.plugin.BrixPlugin;

/**
 * The host carries the platform's data owners and one business plugin, app-tenant, which the standard message link is
 * tested with (standard-link plan §11.1, convergence list). A plugin of the current contract has
 * {@code META-INF/brix/plugin-manifest.yaml} and one {@code BrixPlugin} provider, and nothing else makes it one (root
 * BRX-RS-MANIFEST-001, MANIFEST-011). The plugins of the older model came as Spring auto-configurations with
 * controllers and repositories of their own and described themselves in {@code META-INF/plugin-manifest.json}, which no
 * check of the runtime reads; they were retired on 2026-12-19.
 */
class HostPluginsTest {

    private static final String REQUIRED_PLUGINS = "brix.runtime-shell.required-plugins[";
    private static final String REQUIRED_MODULES = "brix.runtime-shell.required-operational-modules[";

    @Test
    void theHostCarriesThePlatformsOwnersAndOneBusinessPlugin() throws IOException {
        List<Object> plugins = new ArrayList<>();
        for (URL manifest : resources("META-INF/brix/plugin-manifest.yaml")) {
            plugins.add(load(new UrlResource(manifest)).get(0).getProperty("metadata.pluginId"));
        }

        assertThat(plugins).containsExactlyInAnyOrder("platform-audit", "platform-auth", "platform-identity",
            "platform-tenant", "app-tenant");
        assertThat(ServiceLoader.load(BrixPlugin.class).stream()).hasSameSizeAs(plugins);
    }

    /** What {@code application.yml} lists: the runtime does not start a host without one of these. */
    @Test
    void theHostRequiresTheBusinessPlugin() throws IOException {
        assertThat(required(REQUIRED_PLUGINS)).containsExactlyInAnyOrder("platform-identity",
            "platform-audit", "platform-tenant", "app-tenant");
    }

    /** A module that has gone, and that the host still requires, keeps it from starting. */
    @Test
    void theHostRequiresTheOperationalModulesThatItCarries() throws IOException {
        List<String> modules = new ArrayList<>();
        for (URL descriptor : resources("META-INF/brix/platform-operational.yaml")) {
            modules.add(String.valueOf(load(new UrlResource(descriptor)).get(0).getProperty("metadata.id")));
        }

        assertThat(modules).containsExactly("platform-admin");
        assertThat(required(REQUIRED_MODULES)).containsExactlyInAnyOrderElementsOf(modules);
    }

    @Test
    void theHostCarriesNoPluginOfTheOlderModel() throws IOException {
        assertThat(resources("META-INF/plugin-manifest.json")).isEmpty();
    }

    private static List<String> required(String property) throws IOException {
        List<String> required = new ArrayList<>();
        for (PropertySource<?> document : load(new ClassPathResource("application.yml"))) {
            for (String name : ((EnumerablePropertySource<?>) document).getPropertyNames()) {
                if (name.startsWith(property)) {
                    required.add(String.valueOf(document.getProperty(name)));
                }
            }
        }
        return required;
    }

    private static List<URL> resources(String name) throws IOException {
        return Collections.list(HostPluginsTest.class.getClassLoader().getResources(name));
    }

    private static List<PropertySource<?>> load(Resource yaml) throws IOException {
        return new YamlPropertySourceLoader().load(yaml.getFilename(), yaml);
    }
}
