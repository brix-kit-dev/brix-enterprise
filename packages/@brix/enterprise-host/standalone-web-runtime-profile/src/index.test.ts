import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  AuthCapabilityType,
  HttpCapabilityType,
  I18nCapabilityType,
  TenantCapabilityType,
  type AuthCapability,
  type HttpCapability,
  type I18nCapability,
} from '@brix-sdk/runtime-sdk-api-web';

import { createBffSessionAuthState } from '@brix-sdk/platform-auth-web/BffSessionAuthState';
import {
  consoleOf,
  createStandaloneWebBffRuntimeCapabilityBindings,
  createStandaloneWebRuntimeCapabilityBindings,
  startOf,
  type StandaloneWebRuntimeProfileOptions,
} from './index';

/** Where the version before kept the platform's token. */
const FORMER_TOKEN = 'brix:standalone-web-runtime:auth-session:v1';

describe('standalone web runtime profile', () => {
  beforeEach(() => {
    window.sessionStorage.clear();
    Object.defineProperty(window, 'matchMedia', {
      writable: true,
      value: vi.fn().mockImplementation((query: string) => ({
        matches: false,
        media: query,
        onchange: null,
        addListener: vi.fn(),
        removeListener: vi.fn(),
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
        dispatchEvent: vi.fn(),
      })),
    });
    vi.stubGlobal('fetch', vi.fn(async () => json({ authenticated: false, loggedOut: true })));
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('runs the pages of the first setup with nobody signed in: what they send and what they are told is their own', async () => {
    const replace = vi.fn();
    vi.stubGlobal('location', { ...window.location, pathname: '/platform/bootstrap', search: '', replace });
    vi.mocked(fetch).mockImplementation(async () => json({ errorCode: 'endpoint.authentication_required' }, 401));
    const { auth, http } = capabilities();

    await expect(http.request({
      url: '/platform/bootstrap/create-first-admin', method: 'POST', headers: { 'X-Brix-CSRF': 'csrf-b' }, data: {},
    })).rejects.toMatchObject({ status: 401 });

    expect(vi.mocked(fetch).mock.calls.map(call => String(call[0]))).toEqual(['/api/platform/bootstrap/create-first-admin']);
    const headers = new Headers((vi.mocked(fetch).mock.calls[0]?.[1] as RequestInit).headers);
    expect(headers.get('X-Brix-CSRF')).toBe('csrf-b');
    expect(headers.get('Authorization')).toBeNull();
    expect(auth.isAuthenticated()).toBe(false);
    expect(replace, 'nobody is sent to sign in from there').not.toHaveBeenCalled();
  });

  it('shows the texts of the pages in Chinese where it is given them, and as their pages have them otherwise', () => {
    const i18n = createStandaloneWebRuntimeCapabilityBindings({
      languageBundles: [{ locale: 'zh-CN', namespace: 'some-pages', resources: { 'messages.title': '消息' } }],
    }).find(binding => binding.capabilityType === I18nCapabilityType)?.provider.provide() as I18nCapability;

    expect(i18n.t('some-pages:messages.title', { defaultValue: 'Messages' })).toBe('消息');
    expect(i18n.t('some-pages:tenant.listTitle', { defaultValue: 'Tenants' })).toBe('Tenants');
  });

  it.each(['tenant', 'platform', 'bootstrap'] as const)('leaves no token of the former login in the tab (%s)', async which => {
    window.sessionStorage.setItem(FORMER_TOKEN, '{"token":"a token"}');

    if (which === 'bootstrap') {
      capabilities();
    } else {
      await createStandaloneWebBffRuntimeCapabilityBindings(which);
    }

    expect(window.sessionStorage).toHaveLength(0);
  });

  it('starts in a browser that lets the page store nothing', () => {
    // As such a browser does it: asking for the storage already throws.
    vi.spyOn(window, 'sessionStorage', 'get').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError');
    });

    expect(capabilities().auth.isAuthenticated()).toBe(false);
  });

  it('runs a BFF console on its session: no bearer token, CSRF token on writes', async () => {
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => new Response(JSON.stringify(
      String(input) === '/bff/session'
        ? {
            authenticated: true,
            csrfToken: 'csrf-1',
            identity: { id: '21', email: 'staff@example.test' },
            context: { kind: 'actor', tenantId: '42', tenantName: 'Clinic', memberType: 'MEMBER' },
            permissions: ['tenant:profile:read'],
          }
        : { ok: true },
    ), { status: 200, headers: { 'Content-Type': 'application/json' } }));
    const bffSession = createBffSessionAuthState({ navigate: vi.fn() });
    await bffSession.load();

    const runtime = capabilities({ bffSession });
    await runtime.http.get('/tenant/session');
    await runtime.http.post('/tenant/members', {});

    expect(runtime.auth.isAuthenticated()).toBe(true);
    expect(runtime.auth.getToken()).toBeNull();
    expect(runtime.auth.getVerifiedActorContext()?.tenantId).toBe('42');
    const [read, write] = vi.mocked(fetch).mock.calls.slice(-2).map(call => new Headers((call[1] as RequestInit).headers));
    expect(read.get('Authorization')).toBeNull();
    expect(read.get('X-Brix-CSRF')).toBeNull();
    expect(write.get('Authorization')).toBeNull();
    expect(write.get('X-Brix-CSRF')).toBe('csrf-1');
  });

  it('sends the browser back through the BFF login when the session has ended', async () => {
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => String(input) === '/bff/session'
      ? new Response(JSON.stringify({
          authenticated: true,
          csrfToken: 'csrf-1',
          identity: { id: '21' },
          context: { kind: 'actor', tenantId: '42' },
          permissions: [],
        }), { status: 200, headers: { 'Content-Type': 'application/json' } })
      : new Response(JSON.stringify({ errorCode: 'endpoint.authentication_required' }), {
          status: 401, headers: { 'Content-Type': 'application/json' },
        }));
    const navigate = vi.fn();
    const bffSession = createBffSessionAuthState({ navigate });
    await bffSession.load();
    window.history.replaceState(null, '', '/tenant?tab=members');

    await expect(capabilities({ bffSession }).http.get('/tenant/session')).rejects.toBeTruthy();

    expect(navigate).toHaveBeenCalledWith('/bff/login?returnTo=%2Ftenant%3Ftab%3Dmembers');
  });

  it('reads the BFF session before the Runtime starts, so the Host never holds it', async () => {
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => new Response(JSON.stringify(
      String(input) === '/bff/session'
        ? {
            authenticated: true,
            csrfToken: 'csrf-1',
            identity: { id: '21' },
            context: { kind: 'actor', tenantId: '42' },
            permissions: ['tenant:profile:read'],
          }
        : { ok: true },
    ), { status: 200, headers: { 'Content-Type': 'application/json' } }));

    const bindings = await createStandaloneWebBffRuntimeCapabilityBindings('tenant', { apiBaseUrl: '/api' });
    const auth = bindings
      .find(binding => binding.capabilityType === AuthCapabilityType)
      ?.provider.provide() as AuthCapability;

    expect(vi.mocked(fetch).mock.calls.map(call => String(call[0]))).toEqual(['/bff/session']);
    expect(auth.getVerifiedActorContext()?.tenantId).toBe('42');
    expect(auth.getToken()).toBeNull();
    expect(bindings.some(binding => binding.capabilityType === TenantCapabilityType)).toBe(true);
  });

  it("runs the platform console on its own session, in no tenant and without a token", async () => {
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => new Response(JSON.stringify(
      String(input) === '/bff/platform/session'
        ? {
            authenticated: true,
            csrfToken: 'csrf-p',
            identity: { id: '1', email: 'admin@example.test', username: 'admin' },
            context: { kind: 'platform' },
            permissions: ['platform:tenant:read'],
          }
        : { ok: true },
    ), { status: 200, headers: { 'Content-Type': 'application/json' } }));

    const bindings = await createStandaloneWebBffRuntimeCapabilityBindings('platform', { apiBaseUrl: '/api' });
    const { auth, http } = provided(bindings);
    await http.post('/platform/tenants', {});

    expect(vi.mocked(fetch).mock.calls.map(call => String(call[0]))).toEqual(
      ['/bff/platform/session', '/api/platform/tenants']);
    expect(auth.getVerifiedPlatformContext()?.subjectId).toBe('1');
    expect(auth.getToken()).toBeNull();
    const headers = new Headers((vi.mocked(fetch).mock.calls[1]?.[1] as RequestInit).headers);
    expect(headers.get('X-Brix-CSRF')).toBe('csrf-p');
    expect(headers.get('Authorization')).toBeNull();
    expect(window.sessionStorage).toHaveLength(0);
    expect(bindings.some(binding => binding.capabilityType === TenantCapabilityType)).toBe(false);

    vi.mocked(fetch).mockImplementation(async () => json({ loggedOut: true }));
    await auth.logout();
    expect(String(vi.mocked(fetch).mock.lastCall?.[0])).toBe('/bff/platform/logout');
  });

  it.each([
    ['tenant', '/tenant?tab=members', '/bff/login?returnTo=%2Ftenant%3Ftab%3Dmembers'],
    ['platform', '/platform/tenants', '/bff/platform/login?returnTo=%2Fplatform%2Ftenants'],
  ] as const)('sends an ended session of the %s console to its own login', async (which, page, login) => {
    const replace = vi.fn();
    const { pathname, search } = new URL(page, 'https://console.example.test');
    vi.stubGlobal('location', { ...window.location, pathname, search, replace });
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => String(input).endsWith('/session')
      ? json({
          authenticated: true, csrfToken: 'csrf', identity: { id: '1' },
          context: which === 'tenant' ? { kind: 'actor', tenantId: '42' } : { kind: 'platform' }, permissions: [],
        })
      : json({ errorCode: 'endpoint.authentication_required' }, 401));
    const { http } = provided(await createStandaloneWebBffRuntimeCapabilityBindings(which, { apiBaseUrl: '/api' }));

    await expect(http.get('/anything')).rejects.toBeTruthy();

    expect(replace).toHaveBeenCalledWith(login);
  });

  it.each([
    ['an outage', 503, { errorCode: 'BFF_SESSION_UNAVAILABLE' }, '暂时不可用，请稍后再试。'],
    ['a session that is another one by now', 403, { errorCode: 'BFF_CSRF_REJECTED' },
      '登录已经换过，这次的改动没有保存。请刷新页面再试。'],
    ['any other refusal', 403, { errorCode: 'endpoint.permission_denied' }, 'HTTP 403: '],
  ])('has the pages say of %s what to do', async (_, status, answer, says) => {
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) =>
      String(input).endsWith('/session') ? json({ authenticated: false }) : json(answer, status));
    const { http } = provided(
      await createStandaloneWebBffRuntimeCapabilityBindings('platform', { apiBaseUrl: '/api' }),
    );

    await expect(http.post('/platform/tenants', {})).rejects.toMatchObject({ message: says, status });
  });

  it.each(['tenant', 'platform'] as const)('does not start the %s console while nobody knows who is there', async (which) => {
    const later = '{"error":"temporarily_unavailable"}';
    vi.mocked(fetch).mockImplementation(async () => new Response(later, { status: 503 }));
    window.sessionStorage.setItem(FORMER_TOKEN, '{"token":"a token"}');

    await expect(createStandaloneWebBffRuntimeCapabilityBindings(which, {})).rejects.toThrow('BFF_SESSION_UNAVAILABLE');
    expect(window.sessionStorage, 'the token of the former login is gone all the same').toHaveLength(0);
  });

  it.each([
    ['/', 'platform'],
    ['/dashboard', 'platform'],
    ['/platform', 'platform'],
    ['/platform/tenants', 'platform'],
    ['/tenant', 'tenant'],
    ['/tenant/members', 'tenant'],
    ['/tenants', 'platform'],
    // The router takes these for the page /tenant, too.
    ['/Tenant', 'tenant'],
    ['/%74enant/members', 'tenant'],
    ['/%zz', 'platform'],
  ])('says that %s is of the %s console', (path, console) => {
    expect(consoleOf(path)).toBe(console);
  });

  it.each([
    ['/platform/bootstrap', 'bootstrap'],
    ['/platform/bootstrap/sent', 'bootstrap'],
    ['/Platform/Bootstrap', 'bootstrap'],
    ['/%70latform/bootstrap', 'bootstrap'],
    ['/platform/bootstraps', 'platform'],
    ['/platform/login', 'platform'],
    ['/platform', 'platform'],
    ['/tenant', 'tenant'],
  ])('starts %s as %s', (path, as) => {
    expect(startOf(path)).toBe(as);
  });
});

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

function capabilities(options: Partial<StandaloneWebRuntimeProfileOptions> = {}): {
  readonly auth: AuthCapability;
  readonly http: HttpCapability;
} {
  return provided(createStandaloneWebRuntimeCapabilityBindings({ apiBaseUrl: '/api', ...options }));
}

function provided(bindings: ReturnType<typeof createStandaloneWebRuntimeCapabilityBindings>): {
  readonly auth: AuthCapability;
  readonly http: HttpCapability;
} {
  const auth = bindings
    .find(binding => binding.capabilityType === AuthCapabilityType)
    ?.provider.provide() as AuthCapability | undefined;
  const http = bindings
    .find(binding => binding.capabilityType === HttpCapabilityType)
    ?.provider.provide() as HttpCapability | undefined;

  if (!auth || !http) {
    throw new Error('runtime capabilities are not registered');
  }

  return { auth, http };
}
