import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  AuthCapabilityType,
  AuthSessionInstallProvider,
  HttpCapabilityType,
  TenantCapabilityType,
  type AuthCapability,
  type HttpCapability,
} from '@brix-sdk/runtime-sdk-api-web';

import { createBffSessionAuthState } from '@brix-sdk/platform-auth-web/BffSessionAuthState';
import {
  consoleOf,
  createStandaloneWebBffRuntimeCapabilityBindings,
  createStandaloneWebRuntimeCapabilityBindings,
  startsInOldPlatformConsole,
  type StandaloneWebRuntimeProfileOptions,
} from './index';

describe('standalone web runtime auth session storage', () => {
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
  });

  it('restores an installed platform session so HttpCapability keeps sending Authorization after runtime recreation', async () => {
    const firstRuntime = capabilities();
    await firstRuntime.auth.login({
      provider: AuthSessionInstallProvider,
      token: 'platform-token',
      refreshToken: 'refresh-token',
      contextKind: 'platform',
      subjectId: '1001',
      username: 'root',
      primaryRole: 'PLATFORM_SUPER_ADMIN',
      roles: ['PLATFORM_SUPER_ADMIN'],
      permissions: ['platform:admin:read'],
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
    });

    const secondRuntime = capabilities();
    expect(secondRuntime.auth.isAuthenticated()).toBe(true);
    expect(secondRuntime.auth.getVerifiedPlatformContext()?.subjectId).toBe('1001');

    await secondRuntime.http.get('/platform/admins', { page: 0 });

    const request = vi.mocked(fetch).mock.calls[0]?.[1] as RequestInit;
    expect(new Headers(request.headers).get('Authorization')).toBe('Bearer platform-token');
  });

  it('clears the restored session on logout', async () => {
    const runtime = capabilities();
    await runtime.auth.login({
      provider: AuthSessionInstallProvider,
      token: 'platform-token',
      contextKind: 'platform',
      subjectId: '1001',
      roles: [],
      permissions: [],
    });

    await runtime.auth.logout();

    expect(capabilities().auth.isAuthenticated()).toBe(false);
  });

  it('ends the session of the new login, too, when somebody signs out of the old console', async () => {
    const { auth } = await signedInAtTheOldLogin();
    bffAnswers(json({
      authenticated: true, csrfToken: 'csrf-p', identity: { id: '7' }, context: { kind: 'platform' }, permissions: [],
    }), json({ loggedOut: true }));

    await auth.logout();

    const [asked, ended] = vi.mocked(fetch).mock.calls.slice(-2);
    expect(String(asked[0])).toBe('/bff/platform/session');
    expect(String(ended[0])).toBe('/bff/platform/logout');
    expect(ended[1]?.method).toBe('POST');
    expect(new Headers(ended[1]?.headers).get('X-Brix-CSRF')).toBe('csrf-p');
    expect(auth.isAuthenticated()).toBe(false);
    expect(window.sessionStorage).toHaveLength(0);
  });

  it('ends a new login that has opened no session yet', async () => {
    const { auth } = await signedInAtTheOldLogin();

    await auth.logout();

    expect(vi.mocked(fetch).mock.calls.map(call => String(call[0]))).toEqual(
      ['/bff/platform/session', '/bff/platform/logout']);
  });

  it('has only its own session to end at a host without the new login', async () => {
    const { auth } = await signedInAtTheOldLogin();
    vi.mocked(fetch).mockImplementation(async () => json({ errorCode: 'NOT_FOUND' }, 404));

    await auth.logout();

    expect(auth.isAuthenticated()).toBe(false);
  });

  it.each<[string, () => Promise<Response>, () => Promise<Response>]>([
    ['nobody says whether there is a session', async () => json({ error: 'temporarily_unavailable' }, 503),
      async () => json({ loggedOut: true })],
    ['the session cannot be ended', async () => json({ authenticated: false }),
      async () => json({ error: 'temporarily_unavailable' }, 503)],
  ])('does not say that somebody is signed out when %s', async (_, session, logout) => {
    const { auth } = await signedInAtTheOldLogin();
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) =>
      String(input) === '/bff/platform/session' ? session() : logout());

    await expect(auth.logout()).rejects.toThrow(/^BFF_/);

    expect(auth.isAuthenticated(), 'the token of the old login is gone in any case').toBe(false);
    expect(window.sessionStorage).toHaveLength(0);
  });

  it('runs a BFF console on its session: no bearer token, CSRF token on writes', async () => {
    window.sessionStorage.setItem('brix:standalone-web-runtime:auth-session:v1', JSON.stringify({
      version: 1, token: 'legacy-token', contextKind: 'platform', subjectId: '1001', roles: [], permissions: [],
    }));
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
    const assign = vi.fn();
    const { pathname, search } = new URL(page, 'https://console.example.test');
    vi.stubGlobal('location', { ...window.location, pathname, search, assign });
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => String(input).endsWith('/session')
      ? json({
          authenticated: true, csrfToken: 'csrf', identity: { id: '1' },
          context: which === 'tenant' ? { kind: 'actor', tenantId: '42' } : { kind: 'platform' }, permissions: [],
        })
      : json({ errorCode: 'endpoint.authentication_required' }, 401));
    const { http } = provided(await createStandaloneWebBffRuntimeCapabilityBindings(which, { apiBaseUrl: '/api' }));

    await expect(http.get('/anything')).rejects.toBeTruthy();

    expect(assign).toHaveBeenCalledWith(login);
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

    await expect(createStandaloneWebBffRuntimeCapabilityBindings(which, {})).rejects.toThrow('BFF_SESSION_UNAVAILABLE');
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

  it('leaves the pages of the old platform login, and whoever signed in there, with the old console', async () => {
    for (const path of ['/platform/login', '/platform/login/totp', '/platform/setup', '/platform/bootstrap',
      '/platform/bootstrap/sent', '/Platform/login', '/%70latform/setup']) {
      expect(startsInOldPlatformConsole(path), path).toBe(true);
    }
    expect(startsInOldPlatformConsole('/platform/tenants')).toBe(false);
    expect(startsInOldPlatformConsole('/platform/logins')).toBe(false);

    await signedInAtTheOldLogin();
    expect(startsInOldPlatformConsole('/platform/tenants'), 'also after a reload').toBe(true);
    expect(startsInOldPlatformConsole('/tenant'), 'staff have nothing to do with it').toBe(false);
    await capabilities().auth.logout();
    expect(startsInOldPlatformConsole('/platform/tenants')).toBe(false);
  });
});

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

/** What the platform's BFF answers to the question for the session, and then to the logout. */
function bffAnswers(session: Response, logout: Response): void {
  vi.mocked(fetch).mockResolvedValueOnce(session).mockResolvedValueOnce(logout);
}

async function signedInAtTheOldLogin(): Promise<ReturnType<typeof capabilities>> {
  const runtime = capabilities();
  await runtime.auth.login({
    provider: AuthSessionInstallProvider,
    token: 'platform-token',
    contextKind: 'platform',
    subjectId: '1001',
    expiresAt: new Date(Date.now() + 60_000).toISOString(),
  });
  return runtime;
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
