import type {
  FrontendHostCapabilityBinding,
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
} from '@brix-sdk/platform-auth-web/BffSessionAuthState';
import { createBffTenantCapability } from '@brix-sdk/platform-auth-web/BffTenantCapability';
import { I18nCapabilityImpl } from '@brix-sdk/platform-i18n-web';
import { ThemeCapabilityImpl } from '@brix-sdk/platform-frame-web/theme/ThemeCapabilityImpl';
import { defaultPreset } from '@brix-sdk/platform-frame-web/theme/presets/defaultPreset';
import { createHttpCapability } from '@brix-sdk/infra-adapter-http-web';
import {
  NativeDesignTokenResolver,
  nativeUIAdapter,
} from '@brix-sdk/infra-adapter-ui-native';
import {
  GovernancePolicyImpl,
  NavigationCapabilityImpl,
  PageRegistry,
} from '@brix-sdk/platform-navigation-web';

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

/** A console that runs behind the BFF: that of a tenant's staff, or that of the platform's administrators. */
export type BffConsole = 'tenant' | 'platform';

/** What a page load starts as: a console behind the BFF, or the pages of the first setup, where nobody is signed in. */
export type StartedAs = BffConsole | 'bootstrap';

/** Each console has a session and a login of its own (identity-auth BRX-IA-FLOW-005). */
const BFF_SESSIONS: Readonly<Record<BffConsole, BffSessionAuthStateOptions>> = {
  tenant: {},
  platform: {
    sessionUrl: '/bff/platform/session',
    loginUrl: '/bff/platform/login',
    logoutUrl: '/bff/platform/logout',
  },
};

/** What the HTTP capability throws; the pages show its message, which is "HTTP 503: " and the like. */
interface FailedCall {
  message: string;
  readonly status?: number;
  readonly response?: { readonly errorCode?: string } | null;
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

/**
 * Where an earlier version kept the platform's token. A tab that was open during the update still has it, and keeps it
 * until it is closed, whoever signs out. To be removed with point 24 of the identity-auth M1 plan: no tab is that old then.
 */
const FORMER_TOKEN_KEY = 'brix:standalone-web-runtime:auth-session:v1';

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
  forgetFormerToken();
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
    // Frontend BRX-FE-AUTH-003: an ended BFF session sends the browser through the identity
    // protocol surface and back to this page; pages and hooks never handle authentication.
    http.addResponseInterceptor({
      onResponse: response => response,
      onResponseError: error => {
        const failure = error as FailedCall | null;
        if (failure?.status === 401) {
          bffSession.redirectToLogin(window.location.pathname + window.location.search);
        } else if (failure?.status === 503) {
          failure.message = '暂时不可用，请稍后再试。';
        } else if (failure?.status === 403 && failure.response?.errorCode === 'BFF_CSRF_REJECTED') {
          // Refused before anything was done: this page has the CSRF token of a session that is over.
          failure.message = '登录已经换过，这次的改动没有保存。请刷新页面再试。';
        }
        throw error;
      },
    });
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
    designTokenResolver: new NativeDesignTokenResolver(),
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
      provider: { provide: () => nativeUIAdapter },
    },
  ];
}

/**
 * Bindings for a console that runs behind the BFF (root BRX-RS-SECURITY-012). The BFF session is
 * read before the Runtime starts, so the console starts with its context or with none; the
 * Host never holds the session itself and starts a login through the Auth capability. When the
 * BFF does not say whether there is a session, the console does not start: a login could not work either.
 */
export async function createStandaloneWebBffRuntimeCapabilityBindings(
  which: BffConsole,
  options: Omit<StandaloneWebRuntimeProfileOptions, 'bffSession'> = {},
): Promise<readonly FrontendHostCapabilityBinding[]> {
  // First of all: the console may not start, and the token would stay.
  forgetFormerToken();
  const bffSession = createBffSessionAuthState(BFF_SESSIONS[which]);
  await bffSession.load();
  const bindings = createStandaloneWebRuntimeCapabilityBindings({ ...options, bffSession });
  // The staff console's tenant context and switching come from its session (T-26); administrators are in no tenant.
  return which === 'platform' ? bindings : [
    {
      capabilityId: 'tenant',
      capabilityType: TenantCapabilityType,
      provider: { provide: () => createBffTenantCapability(bffSession) },
    },
    ...bindings,
  ];
}

function forgetFormerToken(): void {
  try {
    window.sessionStorage.removeItem(FORMER_TOKEN_KEY);
  } catch {
    // This browser lets the page store nothing, so there is no token either.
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
