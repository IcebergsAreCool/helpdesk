import { expect, test as setup } from "@playwright/test";
import { logIn, statePath, USERS } from "./helpers";

// Logs in once per test user through Keycloak's real login page. The tests
// reuse the stored sessions, so only these steps see the login page.
for (const user of USERS) {
  setup(`log in as ${user}`, async ({ page }) => {
    await page.goto("/");
    await logIn(page, user);
    await expect(page.getByTestId("user-name")).toBeVisible();
    await page.context().storageState({ path: statePath(user) });
  });
}

const WORKING_DAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"];
const TARGETS = {
  CRITICAL: { response: "PT30M", resolution: "PT4H" },
  HIGH: { response: "PT2H", resolution: "PT16H" },
  NORMAL: { response: "PT4H", resolution: "PT40H" },
  LOW: { response: "PT8H", resolution: "PT80H" },
};

// The system starts empty, as in production. An administrator creates what
// the tests need through the API, as an administrator would through the app.
setup("the helpdesk knows the teams and customers of the tests", async ({ browser }) => {
  const context = await browser.newContext({ storageState: statePath("admin") });
  const headers = { "X-Requested-With": "JavaScript" };

  const teams = [
    { id: "first-level", name: "First-level support", skills: ["account", "other"], members: ["agent-0815"] },
    { id: "network", name: "Network", skills: ["network", "outage"], members: ["agent-0815", "lead-network"] },
    { id: "workplace", name: "Workplace", skills: ["hardware", "software"], members: ["lead-network"] },
  ];
  for (const { id, ...team } of teams) {
    const response = await context.request.put(`/api/teams/${id}`, { headers, data: { ...team, customers: [] } });
    expect(response.status(), await response.text()).toBe(200);
  }

  const contract = { level: "PREMIUM", zone: "Europe/Berlin", opens: "08:00", closes: "18:00",
                     workingDays: WORKING_DAYS, holidays: [], targets: TARGETS };
  const registered = await context.request.post("/api/customers", {
    headers, data: { id: "acme", name: "ACME Corporation", contract },
  });
  // A second run finds the customer from the first one.
  expect([201, 409, 422], await registered.text()).toContain(registered.status());
  if (registered.status() === 201) {
    const contact = await context.request.post("/api/customers/acme/contacts", {
      headers, data: { user: "contact-acme", name: "Anna Acme", email: "contact-acme@example.com" },
    });
    expect(contact.status(), await contact.text()).toBe(200);
  }
  await context.close();
});
