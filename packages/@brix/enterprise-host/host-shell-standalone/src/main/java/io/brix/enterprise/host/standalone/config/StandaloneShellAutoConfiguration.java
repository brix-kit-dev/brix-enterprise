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
package io.brix.enterprise.host.standalone.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import io.runtime.orchestrator.bootstrap.RuntimeShellBootstrap;
import io.runtime.orchestrator.bootstrap.RuntimeShellBootstrapProperties;
import io.runtime.orchestrator.bootstrap.RuntimeShellFatalAction;

/**
 * What the standalone host adds to the Runtime Shell: how its process ends when the Runtime Shell cannot go on.
 *
 * <p>The rest comes from the modules on the class path, each with its own auto-configuration, and is set in
 * {@code application.yml}. The host has no business code and imports only the Runtime Shell's bootstrap API.</p>
 *
 * @author Host Assembly Team
 * @since 3.0.0
 */
@AutoConfiguration
@ConditionalOnClass(RuntimeShellBootstrap.class)
public class StandaloneShellAutoConfiguration {

    /**
     * Provides the Host-owned terminal action required by standalone Runtime Shell mode.
     *
     * @param properties Runtime Shell bootstrap properties assembled by the Host
     * @return terminal action that exits the standalone process with the configured code
     */
    @Bean
    @ConditionalOnMissingBean
    public RuntimeShellFatalAction runtimeShellFatalAction(RuntimeShellBootstrapProperties properties) {
        return reason -> System.exit(properties.getFatalExitCode());
    }
}
