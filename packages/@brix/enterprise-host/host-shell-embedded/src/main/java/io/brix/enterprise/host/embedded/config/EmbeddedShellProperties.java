/*
 * Copyright 2026 Brix Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.brix.enterprise.host.embedded.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import io.brix.platform.starter.shell.AbstractShellProperties;

/**
 * Embedded mode Runtime Shell configuration properties.
 *
 * <p>Extends {@link AbstractShellProperties} common fields (moduleId, tenantId, scheduling, lock)
 * and adds embedded-mode-specific in-memory storage / lightweight configuration.</p>
 *
 * <p>There is no webhook or other event bus configuration: a plugin publishes only through its Owner bus, over
 * Kafka on every host (standard-link plan D249, D250), and this host has no event bus until it carries plugins that
 * publish or subscribe to events (D256).</p>
 *
 * <h2>Runtime Shell v3.0.10</h2>
 * <p>These properties describe Host configuration only. Runtime bootstrap,
 * plugin discovery, and readiness rules are owned by runtime-orchestrator.</p>
 *
 * <p>Configure the embedded mode behavior via application.yml:</p>
 * <pre>{@code
 * brix:
 *   shell:
 *     embedded:
 *       module-id: my-plugin
 *       state-store:
 *         max-entries: 10000
 *         default-ttl: PT1H
 * }</pre>
 *
 * @author Host Assembly Team
 * @since 3.0.0
 * @see AbstractShellProperties
 */
@ConfigurationProperties(prefix = "brix.shell.embedded")
public class EmbeddedShellProperties extends AbstractShellProperties {

    /**
     * State store configuration.
     */
    private StateStoreConfig stateStore = new StateStoreConfig();

    /**
     * Embedded mode lock configuration (extends base LockConfig, adds fair lock option).
     */
    private EmbeddedLockConfig embeddedLock = new EmbeddedLockConfig();

    // ==================== Constructors ====================

    public EmbeddedShellProperties() {
        // Embedded mode defaults: smaller thread pool
        setModuleId("embedded-shell");
        getScheduling().setPoolSize(2);
    }

    // ==================== Getters & Setters ====================

    public StateStoreConfig getStateStore() {
        return stateStore;
    }

    public void setStateStore(StateStoreConfig stateStore) {
        this.stateStore = stateStore;
    }

    public EmbeddedLockConfig getEmbeddedLock() {
        return embeddedLock;
    }

    public void setEmbeddedLock(EmbeddedLockConfig embeddedLock) {
        this.embeddedLock = embeddedLock;
    }

    // ==================== Nested Configuration Classes ====================

    /**
     * State store configuration.
     */
    public static class StateStoreConfig {
        private int maxEntries = 10000;
        private Duration defaultTtl = Duration.ofHours(1);

        public int getMaxEntries() {
            return maxEntries;
        }

        public void setMaxEntries(int maxEntries) {
            this.maxEntries = maxEntries;
        }

        public Duration getDefaultTtl() {
            return defaultTtl;
        }

        public void setDefaultTtl(Duration defaultTtl) {
            this.defaultTtl = defaultTtl;
        }
    }

    /**
     * Embedded mode lock configuration (extends base LockConfig, adds fair lock option).
     */
    public static class EmbeddedLockConfig extends LockConfig {
        private boolean fair = false;

        public boolean isFair() {
            return fair;
        }

        public void setFair(boolean fair) {
            this.fair = fair;
        }
    }
}
