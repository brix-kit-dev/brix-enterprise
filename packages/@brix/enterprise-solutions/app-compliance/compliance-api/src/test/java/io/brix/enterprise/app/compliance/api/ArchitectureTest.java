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
package io.brix.enterprise.app.compliance.api;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import io.brix.architecture.guard.BrixArchitectureRules;
import io.brix.architecture.guard.ModuleClasses;

/**
 * app-compliance's api module runs the guard's plugin api profile on its own classes, by its moduleKind: the plugin
 * profile its core and server modules run, and the rules of a published contract (root BRX-RS-MANIFEST-006,
 * MANIFEST-009; standard-link plan queue item 22, 22g, D180; queue item 24, 24f, D192, D194). The classes that
 * already used more than the contract types are listed in META-INF/brix/guard/api-non-contract-users.txt of the
 * test resources, under exemption EX-2026-014.
 */
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests apiRules = BrixArchitectureRules.pluginApiProfile();
}
