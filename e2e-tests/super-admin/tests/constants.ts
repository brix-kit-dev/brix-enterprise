/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

/** Every port, address, route, selector and file name of the suite: no test holds one of its own. */
import path from 'node:path';

const port = (variable: string, usual: number): number => Number(process.env[variable] ?? usual);

/** As in scripts/stack.sh and docker-compose.yml. */
export const PORTS = {
  BACKEND: port('BACKEND_PORT', 8081),
  FRONTEND: port('FRONTEND_PORT', 3001),
  MAILPIT: 28125,
} as const;

/** The console and the hosted pages. A passkey is bound to this name, so the browser must not use 127.0.0.1. */
export const BASE_URL = `http://localhost:${PORTS.FRONTEND}`;
/** The host trusts this address as a proxy, so it learns where a browser is behind the dev server. */
export const BACKEND_URL = `http://127.0.0.1:${PORTS.BACKEND}`;
export const BOOTSTRAP_STATUS_URL = `${BACKEND_URL}/api/platform/bootstrap/status`;
export const MAILPIT_URL = `http://127.0.0.1:${PORTS.MAILPIT}/api/v1`;

/** How long after a login the host of scripts/stack.sh asks for the passkey again before it does something dangerous. */
export const PROOF_COUNTS_MS = 60_000;

/** The files of one stack. `stack.sh up` makes the first one, the tests the other, and `stack.sh down` removes both. */
const STACK = path.join(__dirname, '..', '.stack');
export const FILES = {
  SETUP_CODE: path.join(STACK, 'setup-code'),
  PASSKEY: path.join(STACK, 'passkey.json'),
} as const;

export const ROUTES = {
  CONSOLE: '/platform',
  BOOTSTRAP: '/platform/bootstrap',
  TENANTS: '/platform/tenants',
  MESSAGES: '/platform/messages',
  PLATFORM_LOGIN: '/auth/platform/login',
  PLATFORM_SETUP: '/auth/platform/setup',
  PLATFORM_ACCOUNT: '/auth/platform/account',
  STAFF_SETUP: '/auth/setup',
  NOWHERE: '/platform/no-such-page',
} as const;

/** The pages of the former login with a password, and where they lead whoever is signed in. */
export const FORMER_ROUTES = {
  '/platform/login': ROUTES.CONSOLE,
  '/platform/login/totp': ROUTES.CONSOLE,
  '/platform/setup': ROUTES.CONSOLE,
  '/platform/me/password': ROUTES.PLATFORM_ACCOUNT,
} as const;

/** The console's test ids. */
export const TEST_IDS = {
  CURRENT_USER_NAME: 'current-user-name',
  BOOTSTRAP_SETUP_CODE: 'platform-bootstrap-setup-code',
  BOOTSTRAP_USERNAME: 'platform-bootstrap-username',
  BOOTSTRAP_EMAIL: 'platform-bootstrap-email',
  BOOTSTRAP_SUBMIT: 'platform-bootstrap-submit',
  BOOTSTRAP_SENT: 'platform-bootstrap-sent-login',
  TENANT_CREATE: 'platform-tenant-create',
  TENANT_CREATE_CODE: 'platform-tenant-create-code',
  TENANT_CREATE_NAME: 'platform-tenant-create-name',
  TENANT_CREATE_SUBMIT: 'platform-tenant-create-dialog-submit',
  FIRST_OWNER_OPEN: 'platform-tenant-row-first-owner',
  FIRST_OWNER_EMAIL: 'platform-tenant-first-owner-email',
  FIRST_OWNER_SUBMIT: 'platform-tenant-first-owner-dialog-submit',
  FIRST_OWNER_STATE: 'platform-tenant-first-owner-state',
  MESSAGE_OPEN: 'messages-open',
  MESSAGE_DIALOG: 'platform-message-dialog',
  MESSAGE_SHOW_CONTENT: 'platform-message-show-content',
  CONFIRM: 'confirm-who-you-are',
  CONFIRM_SUBMIT: 'confirm-who-you-are-submit',
} as const;

/** What the console says when nobody has confirmed who they are. */
export const NOT_CONFIRMED = '没有确认是您本人，所以没有做。';

/** The hosted pages have no test ids. These are their texts for the language that playwright.config.ts asks for. */
export const HOSTED_TEXTS = {
  SIGN_IN: '用 passkey 登录',
  NO_SECOND_PASSKEY_YET: '以后再说，进入平台控制台',
  REGISTER: '登记 passkey',
  SKIP_SECOND_PASSKEY: '先不加，下一步',
  CODES_STORED: '我已经存好这些恢复码',
  FINISH: '完成设置',
  FINISHED: '设置完成',
  CONFIRM: '用 passkey 确认',
} as const;
