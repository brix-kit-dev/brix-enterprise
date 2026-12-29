/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 * This software requires a valid Brix Enterprise license.
 */

import { expect } from '@playwright/test';
import { BASE_URL, MAILPIT_URL } from './constants';

const mailpit = async (path: string) => (await fetch(`${MAILPIT_URL}${path}`)).json();

/** The link to this page in the newest mail to this address that has one. The mail may be on its way still. */
export async function linkMailedTo(address: string, route: string): Promise<string> {
  let link: string | undefined;
  await expect.poll(async () => {
    const { messages } = await mailpit(`/search?query=${encodeURIComponent(`to:${address}`)}`);
    for (const { ID } of messages) {
      const { Text } = await mailpit(`/message/${ID}`);
      link ??= Text.match(/https?:\/\/\S+/g)?.find((found: string) => new URL(found).pathname === route);
    }
    return link;
  }, { message: `a mail to ${address} with a link to ${route}`, timeout: 40_000 }).toBeDefined();
  expect(link).toContain(BASE_URL);
  return link!;
}
