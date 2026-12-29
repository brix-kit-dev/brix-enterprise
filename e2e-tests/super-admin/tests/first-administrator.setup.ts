/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

/** Runs before the tests, which find the installation's first administrator signed in. */
import { rmSync } from 'node:fs';
import { test as setup } from '@playwright/test';
import {
  createFirstAdministrator, passkeyDevice, registerPasskey, signIn, waitsForTheFirstAdministrator,
} from './administrator';
import { FILES } from './constants';

setup('the first administrator has a passkey and signs in', async ({ page }) => {
  const isNew = await waitsForTheFirstAdministrator();
  // A run that ended in the middle of the setup may have left a passkey that is good for nothing.
  if (isNew) rmSync(FILES.PASSKEY, { force: true });
  await passkeyDevice(page);
  if (isNew) {
    // Another address for each run: the one before may have used its own.
    const email = `first.${Date.now()}@example.test`;
    await createFirstAdministrator(page, email);
    await registerPasskey(page, email);
  }
  await signIn(page);
  await page.context().storageState({ path: FILES.SESSION });
});
