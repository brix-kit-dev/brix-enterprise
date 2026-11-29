/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Architecture constraint test for the Tenant module.
 * Uses BrixArchitectureRules.coreProfileV2() from the shared Architecture Guard
 * library and tenant-specific v3.0.10 guards.
 *
 * @author Brix Architecture Team
 * @since 3.1.0
 */
package io.brix.enterprise.app.tenant;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import io.brix.architecture.guard.BrixArchitectureRules;
import io.brix.architecture.guard.ModuleClasses;

/**
 * Tenant module architecture constraint test.
 *
 * <p>Automatically enables all 8 architecture red-line guards.
 * Any code commit violating these constraints will cause {@code mvn test} to fail.</p>
 *
 * <p>It reads this module's own classes ({@code ModuleClasses}): not its tests, which may use what plugin code may
 * not, and not the classes of the plugin's api artifact, which its own test reads (standard-link plan queue item 23,
 * 23a, D187).</p>
 */
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests rules = BrixArchitectureRules.coreProfileV2();

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule tenantCoreMustNotDependOnRuntimeShellInternals =
        noClasses()
            .should().dependOnClassesThat().resideInAnyPackage(
                "io.runtime.orchestrator..",
                "io.runtime.sdk.context..",
                "io.runtime.sdk.support..")
            .because("tenant-core is plugin-core and may depend only on capability contracts");
}
