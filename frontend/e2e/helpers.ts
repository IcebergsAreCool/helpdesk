import { expect, type Browser, type Page } from "@playwright/test";

/** The users of the development realm (code/backend/app/src/test/resources/helpdesk-realm.json). */
export const USERS = ["contact-acme", "agent-0815", "lead-network", "admin"] as const;
export type User = (typeof USERS)[number];

export const statePath = (user: User) => `e2e/.auth/${user}.json`;

/** Fills in Keycloak's real login page. In the development realm, every password is the user name. */
export async function logIn(page: Page, user: string) {
  await page.locator("#username").fill(user);
  await page.locator("#password").fill(user);
  await page.locator("#kc-login").click();
}

/** A page in a browser context of its own, with the session that the setup stored for the user. */
export async function pageFor(browser: Browser, user: User): Promise<Page> {
  const context = await browser.newContext({ storageState: statePath(user) });
  return context.newPage();
}

/** Opens a ticket, reloading until the check passes: the modules work through events, a moment later. */
export async function openUntil(page: Page, number: string, check: (page: Page) => Promise<unknown>) {
  await page.goto(`/tickets/${number}`);
  await expect(async () => {
    await page.reload();
    await check(page);
  }).toPass({ timeout: 30_000, intervals: [500, 1_000, 2_000] });
}

/** Opens a ticket once the Teams module has assigned it and the agent may resolve it. */
export async function openWhenAssigned(page: Page, number: string) {
  await openUntil(page, number, (current) =>
    expect(current.getByRole("button", { name: "Resolve" })).toBeVisible({ timeout: 1_000 }));
}

/** Opens a ticket for a customer contact, as the end-to-end tests' tickets are created. */
export async function openTicket(page: Page, title: string, category = "NETWORK") {
  await page.goto("/tickets/new");
  await page.getByLabel("Title").fill(title);
  await page.getByLabel("What happened?").fill("Found by an end-to-end test.");
  await page.getByLabel("Category").selectOption(category);
  await page.getByRole("button", { name: "Open ticket" }).click();
  const number = await page.getByTestId("ticket-number").textContent();
  expect(number).toMatch(/^HD-\d{6}$/);
  return number!;
}
