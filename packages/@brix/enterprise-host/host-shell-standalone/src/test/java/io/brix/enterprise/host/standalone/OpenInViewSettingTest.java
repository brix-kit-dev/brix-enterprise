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
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * A request gives its pooled connection back when its transaction ends (standard-link plan queue item 43, point 43c).
 * At Spring Boot's default a plain controller keeps the connection until its answer is written, however slowly the
 * client reads: twenty slow downloads held all twenty connections, and the relay and the consumers got none.
 */
class OpenInViewSettingTest {

    private static final String OPEN_IN_VIEW = "spring.jpa.open-in-view";

    @Test
    void theHostTurnsItOffInTheDocumentThatSetsTheDatabaseAndNoOtherDocumentTurnsItOn() throws IOException {
        Map<String, Object> settings = new LinkedHashMap<>();
        for (PropertySource<?> document : new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"))) {
            if (document.containsProperty(OPEN_IN_VIEW) || document.containsProperty("spring.datasource.url")) {
                settings.put(String.valueOf(document.getProperty("spring.config.activate.on-profile")),
                    document.getProperty(OPEN_IN_VIEW));
            }
        }

        assertThat(settings).containsExactly(Map.entry("standalone", false));
    }
}
