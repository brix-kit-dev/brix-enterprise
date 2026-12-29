/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

import { expect, test, type Page } from '@playwright/test';
import { ROUTES, TEST_IDS } from './constants';
import { linkMailedTo } from './mail';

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
