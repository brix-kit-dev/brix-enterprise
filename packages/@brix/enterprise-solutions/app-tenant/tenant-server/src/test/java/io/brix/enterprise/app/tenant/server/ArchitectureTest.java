package io.brix.enterprise.app.tenant.server;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import io.brix.architecture.guard.BrixArchitectureRules;
import io.brix.architecture.guard.ModuleClasses;

/** The guard's plugin rules on tenant-server's own classes (root BRX-RS-MANIFEST-008, MANIFEST-009). */
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests PROFILE = BrixArchitectureRules.pluginProfile();
}
