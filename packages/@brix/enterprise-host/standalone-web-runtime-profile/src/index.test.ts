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
  createStandaloneWebBffRuntime,
  createStandaloneWebRuntimeCapabilityBindings,
  menuOf,
  startOf,
  type StandaloneWebRuntimeProfileOptions,
} from './index';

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

    const { capabilityBindings: bindings } = await createStandaloneWebBffRuntime('tenant', { apiBaseUrl: '/api' });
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

    const { capabilityBindings: bindings } = await createStandaloneWebBffRuntime('platform', { apiBaseUrl: '/api' });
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
    const { http } = provided((await createStandaloneWebBffRuntime(which, { apiBaseUrl: '/api' })).capabilityBindings);

    await expect(http.get('/anything')).rejects.toBeTruthy();

    expect(replace).toHaveBeenCalledWith(login);
  });

  it('goes on with the session of the same staff member and tenant that another tab has opened', async () => {
    const session = {
      authenticated: true, csrfToken: 'csrf-1', identity: { id: '1' },
      context: { kind: 'actor', tenantId: '42', contextId: 'ctx-1' }, permissions: [],
    };
    const sent: (string | null)[] = [];
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL, init?: RequestInit) => {
      if (String(input) === '/bff/session') {
        return json(session);
      }
      sent.push(new Headers(init?.headers).get('X-Brix-CSRF'));
      return sent.length === 1 ? json({ errorCode: 'BFF_CSRF_REJECTED' }, 403) : json({ name: 'Clinic' });
    });
    const { http } = provided((await createStandaloneWebBffRuntime('tenant', { apiBaseUrl: '/api' })).capabilityBindings);
    session.csrfToken = 'csrf-2';

    expect(await http.put('/app-tenant/organization-profile', { name: 'Clinic' })).toEqual({ name: 'Clinic' });

    expect(sent).toEqual(['csrf-1', 'csrf-2']);
  });

  it('goes on in the new role of somebody who was given one meanwhile, and the page never hears of it', async () => {
    const session = {
      authenticated: true, csrfToken: 'csrf-1', identity: { id: '1' },
      context: { kind: 'actor', tenantId: '42', contextId: 'ctx-1', memberType: 'MEMBER' }, permissions: ['tenant:member:read'],
    };
    const sent: (string | null)[] = [];
    const replace = vi.fn();
    vi.stubGlobal('location', { ...window.location, pathname: '/tenant/members', search: '', replace });
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL, init?: RequestInit) => {
      if (String(input) === '/bff/session') {
        return json(session);
      }
      sent.push(new Headers(init?.headers).get('Idempotency-Key'));
      return sent.length === 1 ? json({ errorCode: 'endpoint.authentication_required' }, 401) : json({ id: '9' });
    });
    const { auth, http } = provided((await createStandaloneWebBffRuntime('tenant', { apiBaseUrl: '/api' })).capabilityBindings);
    session.context.memberType = 'ADMIN';
    session.permissions = ['tenant:member:invite', 'tenant:member:read'];

    expect((await http.request({
      url: '/tenant/member-invitations', method: 'POST', headers: { 'Idempotency-Key': 'once' }, data: {},
    })).data).toEqual({ id: '9' });

    expect(sent).toEqual(['once', 'once']);
    expect(auth.hasPermission('tenant:member:invite')).toBe(true);
    expect(replace).not.toHaveBeenCalled();
  });

  describe('a call whose token is taken no more', () => {
    async function openMembers(later: (session: object) => Response) {
      const session = {
        authenticated: true, csrfToken: 'csrf-1', identity: { id: '1' },
        context: { kind: 'actor', tenantId: '42', contextId: 'ctx-1' }, permissions: [],
      };
      const replace = vi.fn();
      vi.stubGlobal('location', { ...window.location, pathname: '/tenant/members', search: '', replace });
      let asked = 0;
      let sent = 0;
      vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) => {
        if (String(input) === '/bff/session') {
          asked += 1;
          return asked === 1 ? json(session) : later(session);
        }
        sent += 1;
        return json({ errorCode: 'endpoint.authentication_required' }, 401);
      });
      const { http } = provided(
        (await createStandaloneWebBffRuntime('tenant', { apiBaseUrl: '/api' })).capabilityBindings);
      return { http, replace, sent: () => sent };
    }

    it.each([
      ['of somebody else', { identity: { id: '2' } }],
      ['of theirs in another tenant', { context: { kind: 'actor', tenantId: '43', contextId: 'ctx-2' } }],
    ])('is not sent with a session %s', async (_, other) => {
      const { http, replace, sent } = await openMembers(session => json({ ...session, ...other }));

      await expect(http.get('/tenant/members')).rejects.toMatchObject({ status: 401 });

      expect(sent()).toBe(1);
      expect(replace).toHaveBeenCalledWith('/bff/login?returnTo=%2Ftenant%2Fmembers');
    });

    it('is sent twice at most, and the login is next', async () => {
      const { http, replace, sent } = await openMembers(session => json(session));

      await expect(http.get('/tenant/members')).rejects.toMatchObject({ status: 401 });

      expect(sent()).toBe(2);
      expect(replace).toHaveBeenCalledTimes(1);
    });

    it('leaves the page as it is while nobody can say whose session it is', async () => {
      const { http, replace, sent } = await openMembers(() => json({ error: 'temporarily_unavailable' }, 503));

      await expect(http.post('/tenant/members', {})).rejects.toMatchObject({ message: '暂时不可用，请稍后再试。' });

      expect(sent()).toBe(1);
      expect(replace, 'what was typed stays').not.toHaveBeenCalled();
    });
  });

  it.each([
    ['an outage', 503, { errorCode: 'BFF_SESSION_UNAVAILABLE' }, '暂时不可用，请稍后再试。'],
    ['a session that is another one by now', 403, { errorCode: 'BFF_CSRF_REJECTED' },
      '登录已经换过，这次的改动没有保存。请刷新页面再试。'],
    ['any other refusal', 403, { errorCode: 'endpoint.permission_denied' }, 'HTTP 403: '],
  ])('has the pages say of %s what to do', async (_, status, answer, says) => {
    vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL) =>
      String(input).endsWith('/session') ? json({ authenticated: false }) : json(answer, status));
    const { http } = provided((await createStandaloneWebBffRuntime('platform', { apiBaseUrl: '/api' })).capabilityBindings);

    await expect(http.post('/platform/tenants', {})).rejects.toMatchObject({ message: says, status });
  });

  describe.each([
    ['platform', '/bff/platform/session', '/auth/platform/verify', { kind: 'platform' }],
    ['tenant', '/bff/session', '/auth/verify', { kind: 'actor', tenantId: '42', contextId: 'c-1' }],
  ] as const)('a call of the %s console that needs a proof of who it is', (which, sessionUrl, page, context) => {
    const REFUSED = { errorCode: 'auth.step_up_required' };
    const TENANT = { code: 'clinic', name: 'Clinic' };

    /** What the BFF says of the session, and what the API answers, one after the other. */
    async function openConsole(api: () => Response) {
      const session = {
        authenticated: true, csrfToken: 'csrf-1', identity: { id: '1' }, context, permissions: [],
        authentication: { acr: 'brix:aal2-phr', authTime: '2026-12-31T01:00:00Z' },
      };
      const sent: { call: string; key: string | null; csrf: string | null; body: unknown }[] = [];
      const small = { closed: false, focus: vi.fn(), close: vi.fn() };
      vi.stubGlobal('open', vi.fn(() => small));
      const replace = vi.fn();
      vi.stubGlobal('location', { ...window.location, pathname: '/platform/tenants', search: '', replace });
      vi.mocked(fetch).mockImplementation(async (input: RequestInfo | URL, init?: RequestInit) => {
        if (String(input) === sessionUrl) {
          return json(session);
        }
        const headers = new Headers(init?.headers);
        sent.push({
          call: `${init?.method} ${String(input)}`,
          key: headers.get('Idempotency-Key'),
          csrf: headers.get('X-Brix-CSRF'),
          body: init?.body && JSON.parse(String(init.body)),
        });
        return api();
      });
      const { capabilityBindings, confirmation } = await createStandaloneWebBffRuntime(which, { apiBaseUrl: '/api' });
      return {
        http: provided(capabilityBindings).http, session, sent, replace, confirmation,
        /** The person confirms it in the small window, which opens a new session and closes. */
        confirm: (time = '2026-12-31T01:06:00Z') => {
          confirmation?.open();
          session.csrfToken = 'csrf-2';
          session.authentication.authTime = time;
          small.closed = true;
        },
        asked: () => vi.waitFor(() => expect(confirmation?.step()).toBe('asked')),
      };
    }

    function answers(...these: Response[]): () => Response {
      return () => these.shift() ?? json({ errorCode: 'test.nothing_left' }, 500);
    }

    it('is sent once more as it was, when the person has confirmed who they are, and the page never hears of it', async () => {
      const { http, sent, confirm, asked, replace, confirmation } = await openConsole(
        answers(json(REFUSED, 401), json({ id: '7' }, 201)));
      const created = http.request({
        url: '/platform/tenants', method: 'POST', headers: { 'Idempotency-Key': 'once' }, data: TENANT,
      });
      await asked();
      expect(sent).toHaveLength(1);

      confirm();

      expect(await created).toMatchObject({ status: 201, data: { id: '7' } });
      expect(sent).toEqual([
        { call: 'POST /api/platform/tenants', key: 'once', csrf: 'csrf-1', body: TENANT },
        { call: 'POST /api/platform/tenants', key: 'once', csrf: 'csrf-2', body: TENANT },
      ]);
      expect(confirmation?.step()).toBeNull();
      expect(window.open).toHaveBeenCalledWith(page, expect.any(String), expect.any(String));
      expect(replace, 'the page stays').not.toHaveBeenCalled();
    });

    it('is not sent again when the person gives up, and the page hears why', async () => {
      const { http, sent, asked, confirmation, replace } = await openConsole(answers(json(REFUSED, 401)));
      const created = http.post('/platform/tenants', TENANT);
      await asked();

      confirmation?.cancel();

      await expect(created).rejects.toMatchObject({ status: 401, response: REFUSED });
      expect(sent).toHaveLength(1);
      expect(replace).not.toHaveBeenCalled();
    });

    it('asks once for calls that are refused at the same time', async () => {
      const { http, sent, confirm, asked } = await openConsole(answers(
        json(REFUSED, 401), json(REFUSED, 401), json({ id: '7' }), json({ id: '8' })));
      const both = [http.post('/platform/tenants', TENANT), http.get('/platform/messages/1/payload')];
      await asked();
      confirm();

      expect(await Promise.all(both)).toEqual([{ id: '7' }, { id: '8' }]);
      expect(sent).toHaveLength(4);
      expect(window.open).toHaveBeenCalledTimes(1);
    });

    it('asks nobody twice for one call: refused again, the page hears of it', async () => {
      const { http, sent, confirm, asked, confirmation } = await openConsole(
        answers(json(REFUSED, 401), json(REFUSED, 401)));
      const created = http.post('/platform/tenants', TENANT);
      await asked();
      confirm();

      await expect(created).rejects.toMatchObject({ status: 401, response: REFUSED });
      expect(sent).toHaveLength(2);
      expect(confirmation?.step()).toBeNull();
    });

    it('tells the page why the call failed when it was sent once more', async () => {
      const taken = { errorCode: 'platform-tenant.tenant_code_exists' };
      const { http, confirm, asked } = await openConsole(answers(json(REFUSED, 401), json(taken, 409)));
      const created = http.post('/platform/tenants', TENANT);
      await asked();
      confirm();

      await expect(created).rejects.toMatchObject({ status: 409, response: taken });
    });

    it('goes on with the session that another tab has opened by confirming there', async () => {
      const { http, session, sent } = await openConsole(answers(
        json({ errorCode: 'BFF_CSRF_REJECTED' }, 403), json({ id: '7' }, 201)));
      session.csrfToken = 'csrf-2';

      expect(await http.post('/platform/tenants', TENANT)).toEqual({ id: '7' });

      expect(sent.map(({ csrf }) => csrf)).toEqual(['csrf-1', 'csrf-2']);
    });

    it('asks for a proof also when that session is too old by now', async () => {
      const { http, session, sent, confirm, asked } = await openConsole(answers(
        json({ errorCode: 'BFF_CSRF_REJECTED' }, 403), json(REFUSED, 401), json({ id: '7' }, 201)));
      session.csrfToken = 'csrf-2';
      const created = http.post('/platform/tenants', TENANT);
      await asked();
      confirm();

      expect(await created).toEqual({ id: '7' });
      expect(sent).toHaveLength(3);
    });

    it('does not go on with the session of somebody else', async () => {
      const { http, session, sent, replace } = await openConsole(answers(json({ errorCode: 'BFF_CSRF_REJECTED' }, 403)));
      Object.assign(session, { csrfToken: 'csrf-2', identity: { id: '2' } });

      await expect(http.post('/platform/tenants', TENANT)).rejects.toMatchObject({
        status: 403, message: '登录已经换过，这次的改动没有保存。请刷新页面再试。',
      });

      expect(sent).toHaveLength(1);
      expect(replace, 'the page keeps what was typed').not.toHaveBeenCalled();
    });

    it('does not send a call again without end when the CSRF token is never the right one', async () => {
      const { http, sent } = await openConsole(() => json({ errorCode: 'BFF_CSRF_REJECTED' }, 403));

      await expect(http.post('/platform/tenants', TENANT)).rejects.toMatchObject({
        message: '登录已经换过，这次的改动没有保存。请刷新页面再试。',
      });

      expect(sent).toHaveLength(2);
    });
  });

  it.each(['tenant', 'platform'] as const)('does not start the %s console while nobody knows who is there', async (which) => {
    const later = '{"error":"temporarily_unavailable"}';
    vi.mocked(fetch).mockImplementation(async () => new Response(later, { status: 503 }));

    await expect(createStandaloneWebBffRuntime(which, {})).rejects.toThrow('BFF_SESSION_UNAVAILABLE');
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

  it('shows each console its own menu, and of that what somebody may open', () => {
    const entry = (path: string, permission?: string) => ({ key: path, id: path, title: path, path, permission });
    const menus = [
      entry('/platform', 'platform:tenant:read'),
      entry('/tenant', 'tenant:profile:read'),
      entry('/tenant/members', 'tenant:member:read'),
      { key: 'tools', id: 'tools', title: 'tools', children: [entry('/platform/messages'), entry('/platform/audit-logs', 'platform:audit:read')] },
    ];
    const paths = (console: 'tenant' | 'platform', ...held: string[]) => (
      menuOf(console, menus, (permission) => held.includes(permission))
        .map((menu) => menu.path ?? menu.children?.map((child) => child.path)));

    expect(paths('tenant', 'tenant:profile:read', 'tenant:member:read', 'platform:tenant:read')).toEqual(['/tenant', '/tenant/members']);
    expect(paths('tenant', 'tenant:profile:read')).toEqual(['/tenant']);
    expect(paths('platform', 'platform:tenant:read', 'tenant:member:read')).toEqual(['/platform', ['/platform/messages']]);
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
