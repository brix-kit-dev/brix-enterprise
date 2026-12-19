package io.brix.enterprise.app.tenant.core;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import io.brix.architecture.guard.BrixArchitectureRules;
import io.brix.architecture.guard.ModuleClasses;

/**
 * The guard's plugin rules on tenant-core's own classes: the persistence whitelist, no infrastructure client and no
 * other plugin but through its api artifact (root BRX-RS-MANIFEST-007, DATA-024).
 */
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests PROFILE = BrixArchitectureRules.pluginProfile();
}
