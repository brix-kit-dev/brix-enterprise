/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

import { test } from '@playwright/test';
import { passkeyDevice, signIn } from './administrator';
import { ROUTES } from './constants';

test.use({ storageState: { cookies: [], origins: [] } });

test('the administrator signs in to the console with a passkey, in a browser that has never been there', async ({ page }) => {
  await passkeyDevice(page);
  await signIn(page);
});

test('the page that creates the first administrator leads to the login now that there is one', async ({ page }) => {
  await page.goto(ROUTES.BOOTSTRAP);
  await page.waitForURL((url) => url.pathname === ROUTES.PLATFORM_LOGIN);
});
