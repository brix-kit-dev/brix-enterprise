/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

import { expect, test, type Page } from '@playwright/test';
import { passkeyDevice, signIn } from './administrator';
import { HOSTED_TEXTS, NOT_CONFIRMED, PROOF_COUNTS_MS, ROUTES, TEST_IDS } from './constants';
import { linkMailedTo } from './mail';

// The host does these things only for somebody who has just used the passkey.
test.beforeEach(async ({ page }) => {
  await passkeyDevice(page);
  await signIn(page);
});

/** Creates a tenant and returns its row in the list. */
async function createTenant(page: Page) {
  const code = `e2e-${Date.now()}`;
  await page.goto(ROUTES.TENANTS);
  await page.getByTestId(TEST_IDS.TENANT_CREATE).click();
  await page.getByTestId(TEST_IDS.TENANT_CREATE_CODE).fill(code);
  await page.getByTestId(TEST_IDS.TENANT_CREATE_NAME).fill(`Tenant ${code}`);
  await page.getByTestId(TEST_IDS.TENANT_CREATE_SUBMIT).click();
  return page.getByRole('row').filter({ hasText: code });
}

test('a new tenant is in the list and waits for its first owner', async ({ page }) => {
  const tenant = await createTenant(page);
  await expect(tenant.getByTestId(TEST_IDS.FIRST_OWNER_OPEN)).toBeVisible();
  await page.reload();
  await expect(tenant.getByTestId(TEST_IDS.FIRST_OWNER_OPEN)).toBeVisible();
});

test('the invited first owner gets a mail with a setup link', async ({ page }) => {
  const tenant = await createTenant(page);
  const email = `owner.${Date.now()}@example.test`;
  await tenant.getByTestId(TEST_IDS.FIRST_OWNER_OPEN).click();
  await page.getByTestId(TEST_IDS.FIRST_OWNER_EMAIL).fill(email);
  await page.getByTestId(TEST_IDS.FIRST_OWNER_SUBMIT).click();
  await expect(page.getByTestId(TEST_IDS.FIRST_OWNER_STATE)).toBeVisible();
  await linkMailedTo(email, ROUTES.STAFF_SETUP);
});

test('whoever signed in a while ago confirms with the passkey first, and then the tenant is created', async ({ page }) => {
  test.slow();
  await page.waitForTimeout(PROOF_COUNTS_MS);

  // Escape gives up the question alone: the message below it stays open and says why it does not show its content.
  await page.goto(ROUTES.MESSAGES);
  await page.getByTestId(TEST_IDS.MESSAGE_OPEN).first().click();
  await page.getByTestId(TEST_IDS.MESSAGE_SHOW_CONTENT).click();
  await expect(page.getByTestId(TEST_IDS.CONFIRM)).toBeFocused();
  await page.keyboard.press('Escape');
  await expect(page.getByTestId(TEST_IDS.MESSAGE_DIALOG)).toContainText(NOT_CONFIRMED);

  const tenant = await createTenant(page);
  const opened = page.waitForEvent('popup');
  await page.getByTestId(TEST_IDS.CONFIRM_SUBMIT).click();
  const smallWindow = await opened;
  await passkeyDevice(smallWindow);
  await smallWindow.getByRole('button', { name: HOSTED_TEXTS.CONFIRM }).click();

  await expect(tenant).toHaveCount(1);
  expect(smallWindow.isClosed(), 'the small window has closed itself').toBe(true);
});
