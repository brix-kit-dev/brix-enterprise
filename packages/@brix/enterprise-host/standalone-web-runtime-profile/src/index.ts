import type {
  FrontendHostCapabilityBinding,
  FrontendHostMenuSnapshotEntry,
  FrontendHostRouteSnapshotSource,
} from '@brix-sdk/runtime-orchestrator-web';
import {
  AuthCapabilityType,
  HttpCapabilityType,
  I18nCapabilityType,
  NavigationCapabilityType,
  TenantCapabilityType,
  ThemeCapabilityType,
  UICapabilityType,
  type AuthCapabilityConfig,
  type InternalAuthState,
  type LanguageBundle,
  type RouterServiceLike,
} from '@brix-sdk/runtime-sdk-api-web';
import { AuthCapabilityImpl } from '@brix-sdk/platform-auth-web/AuthCapabilityImpl';
import {
  createBffSessionAuthState,
  type BffSessionAuthState,
  type BffSessionAuthStateOptions,
  type IdentityConfirmation,
} from '@brix-sdk/platform-auth-web/BffSessionAuthState';
import { createBffTenantCapability } from '@brix-sdk/platform-auth-web/BffTenantCapability';
import { I18nCapabilityImpl } from '@brix-sdk/platform-i18n-web';
import { ThemeCapabilityImpl } from '@brix-sdk/platform-frame-web/theme/ThemeCapabilityImpl';
import { defaultPreset } from '@brix-sdk/platform-frame-web/theme/presets/defaultPreset';
import { createHttpCapability, type HttpResponseInterceptor } from '@brix-sdk/infra-adapter-http-web';
import { MuiDesignTokenResolver, muiUIAdapter } from '@brix-sdk/infra-adapter-ui-mui';
import {
  GovernancePolicyImpl,
  NavigationCapabilityImpl,
  PageRegistry,
} from '@brix-sdk/platform-navigation-web';

export type { ConfirmationStep, IdentityConfirmation } from '@brix-sdk/platform-auth-web/BffSessionAuthState';

export interface StandaloneWebRuntimeProfileOptions {
  readonly apiBaseUrl?: string;
  readonly routeSources?: readonly FrontendHostRouteSnapshotSource[];
  /** The texts of the pages in the host's language; a text without one stays as its page has it. */
  readonly languageBundles?: readonly LanguageBundle[];
  /**
   * Session of a console that runs behind the BFF (root BRX-RS-SECURITY-012): the Auth capability
   * reads it and API requests carry its CSRF token; the browser holds no token (frontend
   * BRX-FE-AUTH-002/003). Without one nobody is signed in, as on the pages of the first setup.
   */
  readonly bffSession?: BffSessionAuthState;
}

/** What a console that runs behind the BFF starts with. */
export interface StandaloneWebBffRuntime {
  readonly capabilityBindings: readonly FrontendHostCapabilityBinding[];
  /** Asks who is signed in to confirm who they are, for a call that needs it. The Host shows the question. */
  readonly confirmation: IdentityConfirmation | null;
}

/** A console that runs behind the BFF: that of a tenant's staff, or that of the platform's administrators. */
export type BffConsole = 'tenant' | 'platform';

/** What a page load starts as: a console behind the BFF, or the pages of the first setup, where nobody is signed in. */
export type StartedAs = BffConsole | 'bootstrap';

/** Each console has a session and a login of its own (identity-auth BRX-IA-FLOW-005). */
const BFF_SESSIONS: Readonly<Record<BffConsole, BffSessionAuthStateOptions>> = {
  tenant: { confirmUrl: '/auth/verify' },
  platform: {
    sessionUrl: '/bff/platform/session',
    loginUrl: '/bff/platform/login',
    logoutUrl: '/bff/platform/logout',
    confirmUrl: '/auth/platform/verify',
  },
};

type HttpCapabilityOfRuntime = ReturnType<typeof createHttpCapability>;

/** Of a call that is sent once more: the refusals before, each of which has it sent again one time at most. */
const REFUSED_BEFORE = Symbol('refused before');

/** A call as the HTTP capability has sent it. */
type SentCall = Parameters<HttpCapabilityOfRuntime['request']>[0] & { readonly [REFUSED_BEFORE]?: readonly string[] };

/** What the HTTP capability throws; the pages show its message, which is "HTTP 503: " and the like. */
interface FailedCall {
  message: string;
  readonly status?: number;
  readonly response?: { readonly errorCode?: string } | null;
  readonly config?: SentCall;
}

const ANONYMOUS: InternalAuthState = {
  user: null,
  token: null,
  tenant: null,
  featureFlags: {},
  dataScopes: [],
  loading: false,
  activeContext: null,
  sessionState: 'anonymous',
};

/** Nobody is signed in, and nobody signs in here. */
const NOBODY: AuthCapabilityConfig = {
  getAuthState: () => ANONYMOUS,
  subscribeAuthChange: () => () => undefined,
};

/** The console that a page belongs to. */
export function consoleOf(pathname: string): BffConsole {
  return isAtOrBelow(asRouted(pathname), '/tenant') ? 'tenant' : 'platform';
}

/**
 * What a load of this page starts as. The pages of the first setup open a session of their own at the BFF, which is no
 * login: they send its CSRF token themselves, and say themselves why they are refused.
 */
export function startOf(pathname: string): StartedAs {
  return isAtOrBelow(asRouted(pathname), '/platform/bootstrap') ? 'bootstrap' : consoleOf(pathname);
}

/** The menu of a console: of the entries that lead to its own pages, those that the signed-in user may open. */
export function menuOf(
  console: BffConsole,
  menus: readonly FrontendHostMenuSnapshotEntry[],
  hasPermission: (permission: string) => boolean,
): readonly FrontendHostMenuSnapshotEntry[] {
  return menus.flatMap((menu) => {
    if ((menu.path && consoleOf(menu.path) !== console) || (menu.permission && !hasPermission(menu.permission))) {
      return [];
    }
    if (!menu.children) {
      return menu.path ? [menu] : [];
    }
    const children = menuOf(console, menu.children, hasPermission);
    return menu.path || children.length > 0 ? [{ ...menu, children }] : [];
  });
}

/** The path as the router compares it: decoded, in upper or lower case alike. No page has an encoded slash in its path. */
function asRouted(pathname: string): string {
  try {
    return decodeURIComponent(pathname).toLowerCase();
  } catch {
    return pathname.toLowerCase();
  }
}

function isAtOrBelow(pathname: string, page: string): boolean {
  return pathname === page || pathname.startsWith(`${page}/`);
}

export function createStandaloneWebRuntimeCapabilityBindings(
  options: StandaloneWebRuntimeProfileOptions = {},
): readonly FrontendHostCapabilityBinding[] {
  const bffSession = options.bffSession;
  const auth = new AuthCapabilityImpl(bffSession ?? NOBODY);
  const http = createHttpCapability({
    baseURL: normalizeApiBaseUrl(options.apiBaseUrl),
    ...(bffSession ? { csrfTokenProvider: () => bffSession.csrfToken() } : {}),
    cache: {
      defaultTTL: 0,
    },
  });
  if (bffSession) {
    http.addResponseInterceptor(sessionInterceptor(http, bffSession));
  }
  const pageRegistry = createPageRegistry(options.routeSources ?? []);
  const routerService = createBrowserRouterService();
  const navigation = new NavigationCapabilityImpl({
    routerService: routerService.service,
    pageRegistry,
    governancePolicy: new GovernancePolicyImpl(pageRegistry, {
      allowCrossPluginNavigation: true,
    }),
    pluginId: 'host-shell-standalone-web',
  });
  const i18n = new I18nCapabilityImpl({
    defaultLocale: 'zh-CN',
    fallbackLocale: 'en-US',
    persist: false,
    initialBundles: [...(options.languageBundles ?? [])],
  });
  const theme = new ThemeCapabilityImpl({
    defaultMode: 'light',
    persist: false,
    presets: [defaultPreset],
    designTokenResolver: new MuiDesignTokenResolver(),
  });

  return [
    {
      capabilityId: 'auth',
      capabilityType: AuthCapabilityType,
      provider: { provide: () => auth },
    },
    {
      capabilityId: 'http',
      capabilityType: HttpCapabilityType,
      provider: { provide: () => http },
    },
    {
      capabilityId: 'i18n',
      capabilityType: I18nCapabilityType,
      provider: { provide: () => i18n },
    },
    {
      capabilityId: 'router',
      capabilityType: NavigationCapabilityType,
      provider: {
        provide: () => navigation,
        dispose: () => {
          routerService.dispose();
        },
      },
    },
    {
      capabilityId: 'theme',
      capabilityType: ThemeCapabilityType,
      provider: { provide: () => theme },
    },
    {
      capabilityId: 'ui',
      capabilityType: UICapabilityType,
      provider: { provide: () => muiUIAdapter },
    },
  ];
}

/**
 * What a console behind the BFF runs on (root BRX-RS-SECURITY-012). The BFF session is
 * read before the Runtime starts, so the console starts with its context or with none; the
 * Host never holds the session itself and starts a login through the Auth capability. When the
 * BFF does not say whether there is a session, the console does not start: a login could not work either.
 */
export async function createStandaloneWebBffRuntime(
  which: BffConsole,
  options: Omit<StandaloneWebRuntimeProfileOptions, 'bffSession'> = {},
): Promise<StandaloneWebBffRuntime> {
  const bffSession = createBffSessionAuthState(BFF_SESSIONS[which]);
  await bffSession.load();
  const bindings = createStandaloneWebRuntimeCapabilityBindings({ ...options, bffSession });
  // The staff console's tenant context and switching come from its session (T-26); administrators are in no tenant.
  const tenant: readonly FrontendHostCapabilityBinding[] = which === 'platform' ? [] : [{
    capabilityId: 'tenant',
    capabilityType: TenantCapabilityType,
    provider: { provide: () => createBffTenantCapability(bffSession) },
  }];
  return { capabilityBindings: [...tenant, ...bindings], confirmation: bffSession.confirmation };
}

/**
 * Frontend BRX-FE-AUTH-003: what a refused call means for the session is settled here, and pages and hooks never
 * handle authentication. An ended session sends the browser through the identity protocol surface and back to this
 * page. A call that needs a proof of who it is, one with the CSRF token of the session before, and one with a token that
 * is taken no more were refused before anything was done: each is sent once more as it was, with its idempotency key,
 * when the person has confirmed who they are, or when the browser still has a session of theirs. Asked for it, the BFF
 * gives a session new tokens when its person has another role since (multi-tenant §8.2). While the BFF does not say
 * whose session it is, the page stays as it is: a login could not work either.
 */
function sessionInterceptor(http: HttpCapabilityOfRuntime, session: BffSessionAuthState): HttpResponseInterceptor {
  return {
    onResponse: response => response,
    onResponseError: async error => {
      const failure = error as FailedCall | null;
      const code = failure?.response?.errorCode ?? '';
      const before = failure?.config?.[REFUSED_BEFORE] ?? [];
      const sendAgain = (call: SentCall) => http.request({ ...call, [REFUSED_BEFORE]: [...before, code] } as SentCall);
      const first = failure?.config && !before.includes(code) ? failure.config : null;

      if (failure?.status === 401 && code === 'auth.step_up_required' && session.confirmation) {
        if (first && await session.confirmation.ask()) {
          return sendAgain(first);
        }
      } else if (failure?.status === 401) {
        const theirs = first ? await isStillTheirs(session) : false;
        if (first && theirs) {
          return sendAgain(first);
        }
        if (theirs === undefined) {
          failure.message = LATER;
        } else {
          session.redirectToLogin(window.location.pathname + window.location.search);
        }
      } else if (failure?.status === 503) {
        failure.message = LATER;
      } else if (failure?.status === 403 && code === 'BFF_CSRF_REJECTED') {
        const theirs = first ? await isStillTheirs(session) : false;
        if (first && theirs) {
          return sendAgain(first);
        }
        failure.message = theirs === undefined ? LATER : '登录已经换过，这次的改动没有保存。请刷新页面再试。';
      }
      throw error;
    },
  };
}

const LATER = '暂时不可用，请稍后再试。';

/**
 * Whether the browser has a session of the person that this page was loaded for, in the same tenant; the page goes on
 * with it then. `undefined` while the BFF does not say.
 */
async function isStillTheirs(session: BffSessionAuthState): Promise<boolean | undefined> {
  try {
    return await session.renew() !== null;
  } catch {
    return undefined;
  }
}

function createPageRegistry(
  routeSources: readonly FrontendHostRouteSnapshotSource[],
): PageRegistry {
  const registry = new PageRegistry();
  const pages = routeSources.flatMap(source =>
    source.routes.map(route => ({
      pageId: route.pageId,
      urlPattern: route.path,
      pluginId: source.sourceId,
      title: route.title,
      metadata: {
        permissions: [...route.permissions],
      },
    })),
  );
  registry.registerMany(pages);
  return registry;
}

function createBrowserRouterService(): {
  readonly service: RouterServiceLike;
  readonly dispose: () => void;
} {
  const listeners = new Set<(url: string) => void>();
  const emit = () => {
    const url = window.location.pathname + window.location.search + window.location.hash;
    for (const listener of listeners) {
      listener(url);
    }
  };
  window.addEventListener('popstate', emit);

  return {
    service: {
      navigate(url, options) {
        if (options?.replace) {
          window.history.replaceState(options.state ?? null, '', url);
        } else {
          window.history.pushState(options?.state ?? null, '', url);
        }
        emit();
      },
      replace(url, state) {
        window.history.replaceState(state ?? null, '', url);
        emit();
      },
      goBack() {
        window.history.back();
      },
      goForward() {
        window.history.forward();
      },
      go(delta) {
        window.history.go(delta);
      },
      getCurrentUrl() {
        return window.location.href;
      },
      getCurrentPath() {
        return window.location.pathname;
      },
      getQueryParams() {
        return Object.fromEntries(new URLSearchParams(window.location.search).entries());
      },
      getHash() {
        return window.location.hash;
      },
      onUrlChange(listener) {
        listeners.add(listener);
        return () => {
          listeners.delete(listener);
        };
      },
      isActive(url, exact = false) {
        return exact ? window.location.pathname === url : window.location.pathname.startsWith(url);
      },
    },
    dispose() {
      window.removeEventListener('popstate', emit);
      listeners.clear();
    },
  };
}

function normalizeApiBaseUrl(apiBaseUrl: string | undefined): string {
  const configured = apiBaseUrl?.trim();
  if (!configured) {
    return '/api';
  }
  return configured.endsWith('/') ? configured.slice(0, -1) : configured;
}
