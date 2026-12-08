import { expect, test } from "@playwright/test";
import { openTicket, openUntil, pageFor } from "./helpers";

test("a team lead moves a ticket to another team", async ({ browser }) => {
  const contact = await pageFor(browser, "contact-acme");
  const number = await openTicket(contact, "The VPN client crashes on start");

  const lead = await pageFor(browser, "lead-network");
  await openUntil(lead, number, (page) => expect(page.getByTestId("ticket-team")).toHaveText("network", { timeout: 1_000 }));
  await lead.getByLabel("Team", { exact: true }).selectOption({ label: "Workplace" });
  // The page shows the new team only once the modules have exchanged their
  // events. Until the move is answered, leaving the page would cancel it.
  const moving = lead.waitForResponse((response) => response.url().endsWith("/reassign"));
  await lead.getByRole("button", { name: "Move" }).click();
  expect((await moving).ok()).toBe(true);

  await openUntil(lead, number, (page) => expect(page.getByTestId("ticket-team")).toHaveText("workplace", { timeout: 1_000 }));
});
