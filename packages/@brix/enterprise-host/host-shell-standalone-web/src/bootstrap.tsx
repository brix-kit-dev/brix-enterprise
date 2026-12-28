import {
  StrictMode,
  createRoot,
  isValidElement,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from '@brix-sdk/shared-runtime-web/react';
import { publishFrontendRuntimeIdentityEvidence } from '@brix-sdk/shared-runtime-web/runtime-identity';
import {
  BrowserRouter,
  Navigate,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from '@brix-sdk/shared-runtime-web/router';
import { RuntimeContextProvider, useAuth, useRuntimeContext } from '@brix-sdk/runtime-sdk-react';
import {
  type AuthCapability,
  AuthCapabilityType,
  type AuthRoutePolicy,
  I18nCapabilityType,
  NavigationCapabilityType,
  ThemeCapabilityType,
  UICapabilityType,
} from '@brix-sdk/runtime-sdk-api-web';
import {
  bootstrapFrontendHost,
  type FrontendHostPublishedRouteSnapshot,
  type FrontendHostMenuSnapshotEntry,
  type FrontendHostRouteSnapshotEntry,
} from '@brix-sdk/runtime-orchestrator-web';
import { ProtectedLayout } from '@brix-sdk/platform-frame-web/layouts/ProtectedLayout';
import {
  type BffConsole,
  consoleOf,
  createStandaloneWebBffRuntimeCapabilityBindings,
  createStandaloneWebRuntimeCapabilityBindings,
  startsInOldPlatformConsole,
} from '@brix-sdk/enterprise-standalone-web-runtime-profile';
import { standaloneWebComposition } from './composition/standalone-web.composition';

interface HostSidebarMenuItem {
  key: string;
  label: string;
  icon?: string;
  path?: string;
  children?: HostSidebarMenuItem[];
  order?: number;
}

function toRouteElement(route: FrontendHostRouteSnapshotEntry): ReactNode {
  if (isValidElement(route.element)) {
    return route.element;
  }
  throw new Error(`BRX_HOST_ROUTE_ELEMENT_MISSING:${route.routeId}`);
}

function isProtectedRoute(route: FrontendHostRouteSnapshotEntry): boolean {
  return route.guardPolicy === 'platform-authenticated';
}

/** How a page load authenticates: as a console behind the BFF, or as the old platform console (EX-2026-002). */
type StartedAs = BffConsole | 'old-platform';

/** What the consoles behind the BFF ask of their session, and the page that follows signing out. */
const CONSOLES: Readonly<Record<BffConsole, {
  readonly policy: AuthRoutePolicy;
  readonly signedOutPage: string;
  readonly userName: string;
}>> = {
  tenant: {
    policy: { allowedContexts: ['actor'], tenantContext: 'required' },
    signedOutPage: '/auth/signed-out',
    userName: 'Staff',
  },
  platform: {
    policy: { allowedContexts: ['platform'], tenantContext: 'forbidden' },
    signedOutPage: '/auth/platform/signed-out',
    userName: 'Platform User',
  },
};

function toSidebarMenuItem(menu: FrontendHostMenuSnapshotEntry): HostSidebarMenuItem {
  return {
    key: menu.key,
    label: menu.title,
    icon: menu.icon,
    order: menu.order,
    ...(menu.path ? { path: menu.path } : {}),
    ...(menu.children ? { children: menu.children.map(toSidebarMenuItem) } : {}),
  };
}

function filterMenuByPermissions(
  menu: FrontendHostMenuSnapshotEntry,
  hasPermission: (permission: string) => boolean,
): FrontendHostMenuSnapshotEntry | null {
  if (menu.permission && !hasPermission(menu.permission)) {
    return null;
  }

  const children = menu.children
    ?.map(child => filterMenuByPermissions(child, hasPermission))
    .filter((child): child is FrontendHostMenuSnapshotEntry => child !== null);

  if (!menu.path && (!children || children.length === 0)) {
    return null;
  }

  return {
    ...menu,
    ...(children ? { children } : {}),
  };
}

function resolveAnonymousEntryPath(
  routeSnapshot: FrontendHostPublishedRouteSnapshot,
): string {
  return routeSnapshot.routes.find(route =>
    route.guardPolicy === 'public' &&
    route.authContext === 'anonymous' &&
    route.permissions.length === 0
  )?.path ?? routeSnapshot.defaultPath ?? '/';
}

/** The menu that the signed-in user may see. */
function useMenuItems(routeSnapshot: FrontendHostPublishedRouteSnapshot): HostSidebarMenuItem[] {
  const { hasPermission } = useAuth();
  return useMemo(
    () => routeSnapshot.menus
      .map(menu => filterMenuByPermissions(menu, hasPermission))
      .filter((menu): menu is FrontendHostMenuSnapshotEntry => menu !== null)
      .map(toSidebarMenuItem)
      .sort((left, right) => (left.order ?? 0) - (right.order ?? 0)),
    [hasPermission, routeSnapshot.menus],
  );
}

function useMenuNavigation(): (path: string, options?: { replace?: boolean }) => void {
  const navigate = useNavigate();
  return useCallback((path, options) => {
    navigate(path, { replace: options?.replace });
  }, [navigate]);
}

function SignOutNotConfirmed() {
  return (
    <div role="alert" style={{ padding: 24 }}>
      不能确认已经退出。请刷新页面再看：如果还能看到控制台，请再退出一次。
    </div>
  );
}

/** Pages of the old platform console, whose own guards send whoever is not signed in to the old login. */
function OldPlatformConsoleFrame({
  routeSnapshot,
  children,
}: {
  readonly routeSnapshot: FrontendHostPublishedRouteSnapshot;
  readonly children: ReactNode;
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const auth = useAuth();
  const menuItems = useMenuItems(routeSnapshot);
  const handleNavigate = useMenuNavigation();
  const anonymousEntryPath = resolveAnonymousEntryPath(routeSnapshot);

  const [signOut, setSignOut] = useState<'under way' | 'not confirmed'>();

  const handleLogout = useCallback(async () => {
    setSignOut('under way');
    try {
      // This ends the session of the new login in this browser as well, so somebody has to say so if it cannot be done.
      await auth.logout();
      navigate(anonymousEntryPath, { replace: true });
    } catch {
      setSignOut('not confirmed');
    }
  }, [anonymousEntryPath, auth, navigate]);

  if (signOut) {
    return signOut === 'under way' ? <div style={{ padding: 24 }}>正在退出…</div> : <SignOutNotConfirmed />;
  }
  if (!auth.isAuthenticated) {
    return <>{children}</>;
  }

  return (
    <ProtectedLayout
      branding={{ appName: standaloneWebComposition.runtime.appName }}
      user={{
        name: auth.user?.displayName ?? auth.user?.username ?? 'Platform User',
      }}
      menuItems={menuItems}
      currentPath={location.pathname}
      onNavigate={handleNavigate}
      onLogout={handleLogout}
    >
      {children}
    </ProtectedLayout>
  );
}

/**
 * Admits the pages of a console behind the BFF from its session (frontend BRX-FE-AUTH-002/003): without a
 * session the Runtime sends the browser to the BFF login and back to this page; pages never handle
 * authentication themselves.
 */
function ConsoleFrame({
  which,
  route,
  routeSnapshot,
  startedAs,
  children,
}: {
  readonly which: BffConsole;
  readonly route: FrontendHostRouteSnapshotEntry;
  readonly routeSnapshot: FrontendHostPublishedRouteSnapshot;
  readonly startedAs: StartedAs;
  readonly children: ReactNode;
}) {
  const { policy, signedOutPage, userName } = CONSOLES[which];
  const location = useLocation();
  const auth = useAuth();
  const runtime = useRuntimeContext();
  const menuItems = useMenuItems(routeSnapshot);
  const handleNavigate = useMenuNavigation();
  const authCapability = runtime.getCapability<AuthCapability>(AuthCapabilityType);
  const decision = authCapability?.canAccessRoute({ ...policy, permissions: route.permissions })
    ?? { allowed: false, reason: 'anonymous' as const };
  const returnTo = location.pathname + location.search;
  const hasItsOwnSession = startedAs === which;
  // Signing out also ends the session; the guard must not send the browser back to login then.
  const signingOut = useRef(false);
  const [signOutFailed, setSignOutFailed] = useState(false);

  useEffect(() => {
    if (!hasItsOwnSession) {
      // The console was entered from another console's page: start it with its own session.
      window.location.assign(returnTo);
    } else if (decision.reason === 'anonymous' && !signingOut.current) {
      // The BFF-backed Auth capability sends the browser to log in and back to this page.
      void authCapability?.login({});
    }
  }, [authCapability, decision.reason, hasItsOwnSession, returnTo]);

  const handleLogout = useCallback(async () => {
    signingOut.current = true;
    setSignOutFailed(false);
    try {
      await auth.logout();
      window.location.assign(signedOutPage);
    } catch {
      signingOut.current = false;
      setSignOutFailed(true);
    }
  }, [auth, signedOutPage]);

  if (!hasItsOwnSession || decision.reason === 'anonymous') {
    return <div style={{ padding: 24 }}>正在前往登录…</div>;
  }
  return (
    <ProtectedLayout
      branding={{ appName: standaloneWebComposition.runtime.appName }}
      user={{ name: auth.user?.displayName ?? auth.user?.username ?? userName }}
      menuItems={which === 'platform' ? menuItems : []}
      currentPath={location.pathname}
      onNavigate={handleNavigate}
      onLogout={handleLogout}
    >
      {signOutFailed ? <SignOutNotConfirmed /> : null}
      {decision.allowed ? children : (
        <div role="alert" style={{ padding: 24 }}>你当前的角色不能访问此页面。</div>
      )}
    </ProtectedLayout>
  );
}

function toHostedRouteElement(
  route: FrontendHostRouteSnapshotEntry,
  routeSnapshot: FrontendHostPublishedRouteSnapshot,
  startedAs: StartedAs,
): ReactNode {
  const element = toRouteElement(route);
  const which = consoleOf(route.path);
  if (which === 'platform' && !isProtectedRoute(route)) {
    return element;
  }
  if (which === 'platform' && startedAs === 'old-platform') {
    return <OldPlatformConsoleFrame routeSnapshot={routeSnapshot}>{element}</OldPlatformConsoleFrame>;
  }
  return (
    <ConsoleFrame which={which} route={route} routeSnapshot={routeSnapshot} startedAs={startedAs}>
      {element}
    </ConsoleFrame>
  );
}

function RuntimeEntry({
  routeSnapshot,
  status,
  startedAs,
}: {
  readonly routeSnapshot: FrontendHostPublishedRouteSnapshot;
  readonly status: string;
  readonly startedAs: StartedAs;
}) {
  const defaultPath = routeSnapshot.defaultPath ?? routeSnapshot.routes[0]?.path ?? '/';
  return (
    <main
      id="brix-runtime-entry"
      style={{ minHeight: '100%' }}
      data-runtime-status={status}
      aria-label="Brix runtime entry"
    >
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<Navigate to={defaultPath} replace />} />
          <Route path="/dashboard" element={<Navigate to={defaultPath} replace />} />
          {routeSnapshot.routes.map(route => (
            <Route
              key={route.routeId}
              path={route.path}
              element={toHostedRouteElement(route, routeSnapshot, startedAs)}
            />
          ))}
        </Routes>
      </BrowserRouter>
    </main>
  );
}

export async function bootstrap(): Promise<void> {
  const container = document.getElementById('root');
  if (!container) {
    throw new Error('BRX_HOST_ROOT_MISSING');
  }

  document.title = standaloneWebComposition.runtime.appName;

  // The consoles are separate entries (identity-auth BRX-IA-FLOW-005); the one that a page load starts in
  // decides how it authenticates.
  const { pathname } = window.location;
  const startedAs: StartedAs = startsInOldPlatformConsole(pathname) ? 'old-platform' : consoleOf(pathname);
  const profileOptions = {
    apiBaseUrl: import.meta.env.VITE_API_BASE,
    routeSources: standaloneWebComposition.routes.sources,
  };

  const result = await bootstrapFrontendHost({
    composition: standaloneWebComposition,
    capabilityBindings: startedAs === 'old-platform'
      ? createStandaloneWebRuntimeCapabilityBindings(profileOptions)
      : await createStandaloneWebBffRuntimeCapabilityBindings(startedAs, profileOptions),
    debug: import.meta.env.DEV === true,
  });
  publishFrontendRuntimeIdentityEvidence({
    hostId: standaloneWebComposition.id,
    hostVersion: standaloneWebComposition.version,
    runtimeStatus: result.runtime.status,
    routeSnapshotId: result.routeSnapshot.snapshotId,
    capabilities: {
      router: result.runtimeContext.getCapability(NavigationCapabilityType),
      auth: result.runtimeContext.getCapability(AuthCapabilityType),
      theme: result.runtimeContext.getCapability(ThemeCapabilityType),
      i18n: result.runtimeContext.getCapability(I18nCapabilityType),
      ui: result.runtimeContext.getCapability(UICapabilityType),
    },
  });

  const root = createRoot(container);
  root.render(
    <StrictMode>
      <RuntimeContextProvider value={result.runtimeContext}>
        <RuntimeEntry
          routeSnapshot={result.routeSnapshot}
          status={result.runtime.status}
          startedAs={startedAs}
        />
      </RuntimeContextProvider>
    </StrictMode>
  );
}
