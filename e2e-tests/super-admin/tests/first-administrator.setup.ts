/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

/** Runs before the tests, which find the installation's first administrator with a passkey. */
import { rmSync } from 'node:fs';
import { test as setup } from '@playwright/test';
import {
  createFirstAdministrator, passkeyDevice, registerPasskey, waitsForTheFirstAdministrator,
} from './administrator';
import { FILES } from './constants';

setup('the first administrator has a passkey', async ({ page }) => {
  if (!(await waitsForTheFirstAdministrator())) return;
  // A run that ended in the middle of the setup may have left a passkey that is good for nothing.
  rmSync(FILES.PASSKEY, { force: true });
  await passkeyDevice(page);
  // Another address for each run: the one before may have used its own.
  const email = `first.${Date.now()}@example.test`;
  await createFirstAdministrator(page, email);
  await registerPasskey(page, email);
});
