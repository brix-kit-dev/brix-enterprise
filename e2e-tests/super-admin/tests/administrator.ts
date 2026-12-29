/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

/** The platform administrator of the suite: the passkey device, the setup and the login. */
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { expect, type CDPSession, type Page } from '@playwright/test';
import { BASE_URL, BOOTSTRAP_STATUS_URL, FILES, HOSTED_TEXTS, ROUTES, TEST_IDS } from './constants';
import { linkMailedTo } from './mail';

/** The built-in authenticator of a laptop, whose user is always there and always recognised. */
const LAPTOP = {
  protocol: 'ctap2',
  transport: 'internal',
  hasResidentKey: true,
  hasUserVerification: true,
  isUserVerified: true,
  automaticPresenceSimulation: true,
} as const;

/**
 * Gives a page a passkey device that holds the administrator's passkey, if there is one already. Such a device lives as
 * long as its page, so the passkey is written down as soon as it is made or used, whatever becomes of the test: it counts
 * its uses, and the host refuses one whose count has gone back.
 */
export async function passkeyDevice(page: Page): Promise<void> {
  const browser: CDPSession = await page.context().newCDPSession(page);
  const keep = ({ credential }: { credential: object }): void =>
    writeFileSync(FILES.PASSKEY, JSON.stringify(credential), { mode: 0o600 });
  browser.on('WebAuthn.credentialAdded', keep);
  browser.on('WebAuthn.credentialAsserted', keep);
  await browser.send('WebAuthn.enable');
  const { authenticatorId } = await browser.send('WebAuthn.addVirtualAuthenticator', { options: LAPTOP });
  if (existsSync(FILES.PASSKEY)) {
    const credential = JSON.parse(readFileSync(FILES.PASSKEY, 'utf8'));
    await browser.send('WebAuthn.addCredential', { authenticatorId, credential });
  }
}

/** Whether the installation still waits for its first administrator, who has a passkey only after that. */
export async function waitsForTheFirstAdministrator(): Promise<boolean> {
  const answer = await fetch(BOOTSTRAP_STATUS_URL);
  expect(answer.status, 'the host says whether it has an administrator').toBe(200);
  return ((await answer.json()) as { open: boolean }).open;
}

/** Creates the first administrator of the installation on the console's page for it, with the setup code. */
export async function createFirstAdministrator(page: Page, email: string): Promise<void> {
  await page.goto(ROUTES.BOOTSTRAP);
  const setupCode = readFileSync(FILES.SETUP_CODE, 'utf8').trim();
  await page.getByTestId(TEST_IDS.BOOTSTRAP_SETUP_CODE).fill(setupCode);
  await page.getByTestId(TEST_IDS.BOOTSTRAP_USERNAME).fill(email.split('@')[0]);
  await page.getByTestId(TEST_IDS.BOOTSTRAP_EMAIL).fill(email);
  const opened = page.waitForResponse((answer) => new URL(answer.url()).pathname === '/bff/bootstrap/session');
  await page.getByTestId(TEST_IDS.BOOTSTRAP_SUBMIT).click();
  await expect(page.getByTestId(TEST_IDS.BOOTSTRAP_SENT)).toBeVisible();

  // Root S-20: the session's token never reaches the browser. What the page has of the session it keeps in memory, and
  // the setup code too (super-admin BRX-SA-BOOT-003).
  const session = (await (await opened).json()) as Record<string, unknown>;
  expect(Object.keys(session).sort()).toEqual(['csrfToken', 'expiresIn']);
  const cookie = (await page.context().cookies()).find(({ name }) => name === '__Host-brix-bootstrap-session');
  expect(cookie).toMatchObject({ httpOnly: true, secure: true, sameSite: 'Strict' });
  const kept = await page.evaluate(() => JSON.stringify([{ ...localStorage }, { ...sessionStorage }]));
  expect(
    kept.includes(String(session.csrfToken)) || kept.includes(setupCode) || /eyJ[\w-]+\.eyJ/.test(kept),
    'the browser storage has none of it',
  ).toBe(false);
}

/** Opens the link that the administrator was mailed, and registers a passkey with it. */
export async function registerPasskey(page: Page, email: string): Promise<void> {
  await page.goto(await linkMailedTo(email, ROUTES.PLATFORM_SETUP));
  await page.getByRole('button', { name: HOSTED_TEXTS.REGISTER, exact: true }).click();
  await page.getByRole('button', { name: HOSTED_TEXTS.SKIP_SECOND_PASSKEY }).click();
  await page.getByText(HOSTED_TEXTS.CODES_STORED).click();
  await page.getByRole('button', { name: HOSTED_TEXTS.FINISH }).click();
  await expect(page.getByRole('heading', { name: HOSTED_TEXTS.FINISHED })).toBeVisible();
}

/** Opens the console without a session: it leads to the hosted login page, and back after the login. */
export async function signIn(page: Page, address: string = ROUTES.CONSOLE): Promise<void> {
  await page.goto(address);
  await page.waitForURL((url) => url.pathname === ROUTES.PLATFORM_LOGIN);
  await page.getByRole('button', { name: HOSTED_TEXTS.SIGN_IN }).click();
  // Whoever has one passkey only is asked for a second one first.
  await page.getByRole('button', { name: HOSTED_TEXTS.NO_SECOND_PASSKEY_YET }).click();
  await expect(page.getByTestId(TEST_IDS.CURRENT_USER_NAME)).toBeVisible();
  await expect(page).toHaveURL(BASE_URL + ROUTES.CONSOLE);
}
