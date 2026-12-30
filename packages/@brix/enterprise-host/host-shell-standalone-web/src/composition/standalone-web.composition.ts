import type { FrontendHostComposition } from '@brix-sdk/runtime-orchestrator-web';
import type { LanguageBundle } from '@brix-sdk/runtime-sdk-api-web';
import { createPlatformAdminRouteSnapshotSource, PLATFORM_ADMIN_ZH_CN } from './platform-admin-route-snapshot';
import { createPlatformTenantRouteSnapshotSource } from './platform-tenant-route-snapshot';

/** Where the addresses of the platform's former login lead: people have them in their bookmarks and by heart. */
export const formerPages: Readonly<Record<string, string>> = {
  '/platform/login/*': '/platform',
  '/platform/setup/*': '/platform',
  '/platform/me/password': '/platform/me/security',
};

/** This host speaks Chinese; a page without texts of its own in Chinese speaks English. */
export const languageBundles: readonly LanguageBundle[] = [PLATFORM_ADMIN_ZH_CN];

export const standaloneWebComposition: FrontendHostComposition = {
  id: 'host-shell-standalone-web',
  version: '3.2.0',
  profileName: 'standalone-web',
  hostKind: 'standalone-web',
  runtime: {
    appName: 'Brix Platform',
    appVersion: '3.2.0',
    strictMode: true,
  },
  runtimeContext: {
    moduleId: 'host-shell-standalone-web',
    tenantId: 'host',
  },
  capabilities: {
    required: ['auth', 'http', 'i18n', 'router', 'theme', 'ui'],
    optional: [],
  },
  routes: {
    mode: 'snapshot',
    snapshotId: 'standalone-web.routes.v1',
    defaultRouteId: 'platform-admin.dashboard',
    hostCapabilities: ['auth', 'http', 'i18n', 'router', 'theme', 'ui'],
    sources: [
      createPlatformAdminRouteSnapshotSource(),
      createPlatformTenantRouteSnapshotSource(),
    ],
  },
} as const;
