import { expect, test } from "@playwright/test";
import { openWhenAssigned, pageFor } from "./helpers";

test("a contact opens a ticket, an agent resolves it, the contact sees the solution", async ({ browser }) => {
  const contact = await pageFor(browser, "contact-acme");
  await contact.goto("/tickets/new");
  await contact.getByLabel("Title").fill("VPN is down in Hamburg");
  await contact.getByLabel("What happened?").fill("Nobody can connect since 8:00.");
  await contact.getByLabel("Category").selectOption("NETWORK");
  await contact.getByRole("button", { name: "Open ticket" }).click();
  const number = await contact.getByTestId("ticket-number").textContent();

  const agent = await pageFor(browser, "agent-0815");
  await openWhenAssigned(agent, number!);
  await agent.getByLabel("Solution").fill("Restarted the VPN gateway.");
  await agent.getByRole("button", { name: "Resolve" }).click();
  await expect(agent.getByTestId("ticket-status")).toHaveText("Resolved");

  await contact.reload();
  await expect(contact.getByText("Restarted the VPN gateway.")).toBeVisible();
});
