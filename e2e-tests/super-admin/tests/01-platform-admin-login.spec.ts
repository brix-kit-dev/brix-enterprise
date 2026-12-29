/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

import { test } from '@playwright/test';
import { passkeyDevice, signIn } from './administrator';

test.use({ storageState: { cookies: [], origins: [] } });

test('the administrator signs in to the console with a passkey, in a browser that has never been there', async ({ page }) => {
  await passkeyDevice(page);
  await signIn(page);
});
