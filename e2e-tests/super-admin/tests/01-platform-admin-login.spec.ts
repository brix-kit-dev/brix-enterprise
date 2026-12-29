/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

import { expect, test } from '@playwright/test';
import { passkeyDevice, signIn } from './administrator';
import { BASE_URL, FORMER_ROUTES, ROUTES, TEST_IDS } from './constants';

test.use({ storageState: { cookies: [], origins: [] } });

test('the administrator signs in to the console with a passkey, in a browser that has never been there', async ({ page }) => {
  await passkeyDevice(page);
  await signIn(page);
});

test('the addresses of the former login lead to the one with a passkey, and to what took their place', async ({ page }) => {
  await passkeyDevice(page);
  await signIn(page, '/platform/login?returnTo=%2Fold');
  for (const [former, now] of Object.entries(FORMER_ROUTES)) {
    await page.goto(`${former}?token=old`);
    await expect(page, former).toHaveURL(BASE_URL + now);
  }
  await page.goto(ROUTES.CONSOLE);
  await expect(page.getByTestId(TEST_IDS.CURRENT_USER_NAME)).toBeVisible();
});

test('an address that no page has says so and leads back', async ({ page }) => {
  await passkeyDevice(page);
  await page.goto(ROUTES.NOWHERE);
  await expect(page.getByRole('alert')).toContainText('没有这个页面');

  await page.getByRole('link', { name: '回到首页' }).click();

  await page.waitForURL((url) => url.pathname === ROUTES.PLATFORM_LOGIN);
});

test('the page that creates the first administrator leads to the login now that there is one', async ({ page }) => {
  await page.goto(ROUTES.BOOTSTRAP);
  await page.waitForURL((url) => url.pathname === ROUTES.PLATFORM_LOGIN);
});
