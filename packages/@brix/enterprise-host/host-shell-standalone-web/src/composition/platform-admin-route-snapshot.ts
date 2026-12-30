import {
  createPlatformAdminMenuSnapshot,
  createPlatformAdminRouteSnapshot,
} from '@brix-sdk/platform-admin-web';
import type { FrontendHostRouteSnapshotSource } from '@brix-sdk/runtime-orchestrator-web';

/** The console's texts in Chinese. */
export { PLATFORM_ADMIN_ZH_CN } from '@brix-sdk/platform-admin-web';

export function createPlatformAdminRouteSnapshotSource(): FrontendHostRouteSnapshotSource {
  return {
    sourceId: 'platform-admin',
    defaultRouteId: 'platform-admin.dashboard',
    routes: createPlatformAdminRouteSnapshot(),
    menus: createPlatformAdminMenuSnapshot(),
  };
}
