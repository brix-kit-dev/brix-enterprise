/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

/**
 * The super-admin suite runs against a real installation, which scripts/stack.sh starts and ends. Only the dev server
 * that serves the console is started from here.
 */
import { defineConfig, devices } from '@playwright/test';
import { BACKEND_URL, BASE_URL, FILES, PORTS } from './tests/constants';

const isCI = !!process.env.CI;

export default defineConfig({
  testDir: './tests',

  // One test at a time: they share one administrator, whose passkey counts its uses. None is tried again: a test that
  // fails now and then has found something as well.
  workers: 1,
  forbidOnly: isCI,

  timeout: 90_000,
  expect: { timeout: 15_000 },

  reporter: isCI
    ? [['list'], ['github'], ['html', { open: 'never' }]]
    : [['list'], ['html', { open: 'on-failure' }]],

  use: {
    ...devices['Desktop Chrome'],
    baseURL: BASE_URL,
    locale: 'zh-CN',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    actionTimeout: 15_000,
    navigationTimeout: 30_000,
  },

  projects: [
    { name: 'setup', testMatch: '*.setup.ts' },
    { name: 'chromium', dependencies: ['setup'], use: { storageState: FILES.SESSION } },
  ],

  webServer: {
    command: 'pnpm --filter @brix-sdk/enterprise-host-standalone-web run dev',
    cwd: '../..',
    url: BASE_URL,
    timeout: 180_000,
    env: { BACKEND_URL, VITE_PORT: String(PORTS.FRONTEND) },
  },
});
