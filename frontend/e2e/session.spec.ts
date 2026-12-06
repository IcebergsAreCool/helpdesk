import { expect, test } from "@playwright/test";
import { logIn, pageFor } from "./helpers";

test("a user logs in through Keycloak and out again", async ({ page }) => {
  await page.goto("/tickets/new");
  await logIn(page, "contact-acme");

  await expect(page).toHaveURL(/\/tickets\/new$/);
  await expect(page.getByTestId("user-name")).toHaveText("Anna Acme");

  await page.getByRole("link", { name: "Log out" }).click();
  await expect(page.locator("#kc-login")).toBeVisible();
});

test("an expired session leads through the login back to the same page", async ({ browser }) => {
  const contact = await pageFor(browser, "contact-acme");
  await contact.goto("/?show=all");
  await expect(contact.getByRole("heading", { name: "Tickets" })).toBeVisible();

  // The helpdesk's session ends; Keycloak's own session is still alive.
  await contact.context().clearCookies({ name: /^q_session/ });
  await contact.reload();

  await expect(contact).toHaveURL(/\/\?show=all$/);
  await expect(contact.getByTestId("user-name")).toHaveText("Anna Acme");
});
