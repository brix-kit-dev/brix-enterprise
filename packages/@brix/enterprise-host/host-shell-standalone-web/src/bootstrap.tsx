import {
  StrictMode,
  createRoot,
  isValidElement,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
  useSyncExternalStore,
  type ReactNode,
} from '@brix-sdk/shared-runtime-web/react';
import { publishFrontendRuntimeIdentityEvidence } from '@brix-sdk/shared-runtime-web/runtime-identity';
import {
  BrowserRouter,
  Link,
  Navigate,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from '@brix-sdk/shared-runtime-web/router';
import { RuntimeContextProvider, useAuth, useRuntimeContext, useTheme, useUI } from '@brix-sdk/runtime-sdk-react';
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
  type ConfirmationStep,
  consoleOf,
  createStandaloneWebBffRuntime,
  createStandaloneWebRuntimeCapabilityBindings,
  type IdentityConfirmation,
  menuOf,
  type StandaloneWebBffRuntime,
  type StartedAs,
  startOf,
} from '@brix-sdk/enterprise-standalone-web-runtime-profile';
import { formerPages, languageBundles, standaloneWebComposition } from './composition/standalone-web.composition';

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

/** What the consoles behind the BFF ask of their session, their first page, and the page that follows signing out. */
const CONSOLES: Readonly<Record<BffConsole, {
  readonly policy: AuthRoutePolicy;
  readonly home: string;
  readonly signedOutPage: string;
  readonly userName: string;
}>> = {
  tenant: {
    policy: { allowedContexts: ['actor'], tenantContext: 'required' },
    home: '/tenant',
    signedOutPage: '/auth/signed-out',
    userName: 'Staff',
  },
  platform: {
    policy: { allowedContexts: ['platform'], tenantContext: 'forbidden' },
    home: '/platform',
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

/** The menu that the signed-in user may see in this console. */
function useMenuItems(which: BffConsole, routeSnapshot: FrontendHostPublishedRouteSnapshot): HostSidebarMenuItem[] {
  const { hasPermission } = useAuth();
  return useMemo(
    () => menuOf(which, routeSnapshot.menus, hasPermission)
      .map(toSidebarMenuItem)
      .sort((left, right) => (left.order ?? 0) - (right.order ?? 0)),
    [hasPermission, routeSnapshot.menus, which],
  );
}

function useMenuNavigation(): (path: string, options?: { replace?: boolean }) => void {
  const navigate = useNavigate();
  return useCallback((path, options) => {
    navigate(path, { replace: options?.replace });
  }, [navigate]);
}

/** Below the address of a console the way home leads there. Any other address does not say which one somebody uses. */
function NoSuchPage() {
  const { pathname } = useLocation();
  const { home } = CONSOLES[consoleOf(pathname)];
  return (
    <div role="alert" style={{ padding: 24 }}>
      没有这个页面。{pathname.toLowerCase().startsWith(`${home}/`) && <Link to={home}>回到首页</Link>}
    </div>
  );
}

function SignOutNotConfirmed() {
  return (
    <div role="alert" style={{ padding: 24 }}>
      不能确认已经退出。请刷新页面再看：如果还能看到控制台，请再退出一次。
    </div>
  );
}

/** What each console asks for: its login page takes the same proof (identity-auth §12). */
const PROOFS: Readonly<Record<BffConsole, {
  readonly button: string;
  readonly asked: string;
  readonly waiting: string;
}>> = {
  tenant: {
    button: '打开小窗口',
    asked: '做这一步以前，要再输一次密码和验证码，确认是您本人。确认在一个小窗口里做，做完它会自己关上，这里接着做。这一页填过的内容都还在。',
    waiting: '请在小窗口里输入密码和验证码。确认以后，这里会接着做。',
  },
  platform: {
    button: '用 passkey 确认',
    asked: '做这一步以前，要先用 passkey 确认是您本人。确认在一个小窗口里做，做完它会自己关上，这里接着做。这一页填过的内容都还在。',
    waiting: '请在小窗口里用 passkey 确认。确认以后，这里会接着做。',
  },
};

const CONFIRMATION_TEXTS: Readonly<Record<Exclude<ConfirmationStep, 'asked' | 'waiting'>, string>> = {
  not_confirmed: '小窗口关上了，还没有确认是您本人。请再打开一次。',
  blocked: '浏览器没有让小窗口打开。请允许这个网站打开弹出窗口，再试一次。',
  unavailable: '现在查不到有没有确认，正在再试。这一页填过的内容都还在。',
};

/** Asks who is signed in to confirm it before a call that needs it. It covers the page, which stays as it is. */
function ConfirmWhoYouAre({ which, confirmation }: {
  readonly which: BffConsole;
  readonly confirmation: IdentityConfirmation;
}) {
  const { Modal } = useUI();
  const proof = PROOFS[which];
  const step = useSyncExternalStore(confirmation.subscribe, confirmation.step);
  return (
    <Modal
      open={step !== null}
      title="先确认是您本人"
      size="small"
      closeOnOverlayClick={false}
      showCloseButton={false}
      confirmText={step === 'asked' ? proof.button : '再打开小窗口'}
      cancelText="先不做"
      onConfirm={step === 'unavailable' ? undefined : confirmation.open}
      onCancel={confirmation.cancel}
      onClose={confirmation.cancel}
      data-testid="confirm-who-you-are"
    >
      <div role="status">
        {step === 'asked' || step === 'waiting' ? proof[step] : step && CONFIRMATION_TEXTS[step]}
      </div>
    </Modal>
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
  const menuItems = useMenuItems(which, routeSnapshot);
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
      menuItems={menuItems}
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
  return (
    <ConsoleFrame which={which} route={route} routeSnapshot={routeSnapshot} startedAs={startedAs}>
      {element}
    </ConsoleFrame>
  );
}

/** Everything on the page, also what lies above it, is drawn in the theme of the console. */
function Themed({ children }: { readonly children: ReactNode }) {
  const { ThemeProvider } = useUI();
  const { resolvedMode } = useTheme();
  return <ThemeProvider theme={resolvedMode}>{children}</ThemeProvider>;
}

function RuntimeEntry({
  routeSnapshot,
  status,
  startedAs,
  confirmation,
}: {
  readonly routeSnapshot: FrontendHostPublishedRouteSnapshot;
  readonly status: string;
  readonly startedAs: StartedAs;
  readonly confirmation: IdentityConfirmation | null;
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
          {/* After the pages: of two routes with the same path the first one counts. */}
          {Object.entries(formerPages).map(([path, now]) => (
            <Route key={path} path={path} element={<Navigate to={now} replace />} />
          ))}
          <Route path="*" element={<NoSuchPage />} />
        </Routes>
      </BrowserRouter>
      {confirmation && startedAs !== 'bootstrap' && <ConfirmWhoYouAre which={startedAs} confirmation={confirmation} />}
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
  // decides whose session it runs on.
  const startedAs = startOf(window.location.pathname);
  const profileOptions = {
    apiBaseUrl: import.meta.env.VITE_API_BASE,
    routeSources: standaloneWebComposition.routes.sources,
    languageBundles,
  };

  const { capabilityBindings, confirmation }: StandaloneWebBffRuntime = startedAs === 'bootstrap'
    ? { capabilityBindings: createStandaloneWebRuntimeCapabilityBindings(profileOptions), confirmation: null }
    : await createStandaloneWebBffRuntime(startedAs, profileOptions);
  const result = await bootstrapFrontendHost({
    composition: standaloneWebComposition,
    capabilityBindings,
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
        <Themed>
          <RuntimeEntry
            routeSnapshot={result.routeSnapshot}
            status={result.runtime.status}
            startedAs={startedAs}
            confirmation={confirmation}
          />
        </Themed>
      </RuntimeContextProvider>
    </StrictMode>
  );
}
