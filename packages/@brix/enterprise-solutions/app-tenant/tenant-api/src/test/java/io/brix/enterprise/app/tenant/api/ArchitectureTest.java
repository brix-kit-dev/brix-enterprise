package io.brix.enterprise.app.tenant.api;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import io.brix.architecture.guard.BrixArchitectureRules;
import io.brix.architecture.guard.ModuleClasses;

/**
 * tenant-api is the {@code moduleKind=plugin-api} artifact of app-tenant: the guard's plugin api profile on its own
 * classes (root BRX-RS-MANIFEST-006, MANIFEST-009).
 */
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests PROFILE = BrixArchitectureRules.pluginApiProfile();
}
