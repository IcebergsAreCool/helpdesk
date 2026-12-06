import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { expect, test } from "vitest";
import { problem, server } from "../test/server";
import { renderPage, TestProviders } from "../test/TestProviders";
import { aTicket } from "../test/tickets";
import { NewTicketForm } from "./NewTicketForm";

test("shows the core's violation next to the priority field", async () => {
  server.use(
    http.post("/api/tickets", () =>
      problem({
        type: "https://helpdesk.example.com/problems/invalid-request",
        title: "The request breaks business rules",
        status: 422,
        violations: [
          {
            field: "priority",
            code: "priority.critical-not-allowed",
            message: "Critical priority is reserved for outages and premium contracts.",
          },
        ],
      }),
    ),
  );
  render(<NewTicketForm />, { wrapper: TestProviders });

  await userEvent.type(screen.getByLabelText("Title"), "Printer on floor 3 jams");
  await userEvent.type(screen.getByLabelText("What happened?"), "Every second page jams.");
  await userEvent.selectOptions(screen.getByLabelText("Priority"), "CRITICAL");
  await userEvent.click(screen.getByRole("button", { name: "Open ticket" }));

  expect(await screen.findByText(/reserved for outages/)).toBeVisible();
  expect(screen.getByLabelText("Priority")).toHaveAccessibleDescription(/reserved for outages/);
  expect(screen.getByLabelText("Priority")).toHaveAttribute("aria-invalid", "true");
});

test("keeps what the user typed when the core rejects the ticket", async () => {
  server.use(
    http.post("/api/tickets", () =>
      problem({
        type: "https://helpdesk.example.com/problems/invalid-request",
        title: "The request breaks business rules",
        status: 422,
        violations: [{ field: "title", code: "title.length", message: "The title must have between 5 and 200 characters." }],
      }),
    ),
  );
  render(<NewTicketForm />, { wrapper: TestProviders });

  await userEvent.type(screen.getByLabelText("Title"), "Printer jams");
  await userEvent.type(screen.getByLabelText("What happened?"), "Every second page jams.");
  await userEvent.click(screen.getByRole("button", { name: "Open ticket" }));

  expect(await screen.findByText(/between 5 and 200 characters/)).toBeVisible();
  expect(screen.getByLabelText("Title")).toHaveValue("Printer jams");
  expect(screen.getByLabelText("What happened?")).toHaveValue("Every second page jams.");
});

test("opens the new ticket's page after it was created", async () => {
  let sent: unknown;
  server.use(
    http.post("/api/tickets", async ({ request }) => {
      sent = await request.json();
      return HttpResponse.json({ number: "HD-004712" }, { status: 201 });
    }),
    http.get("/api/tickets/HD-004712", () =>
      HttpResponse.json(aTicket({ number: "HD-004712", title: "Printer on floor 3 jams" }), { headers: { ETag: '"0"' } }),
    ),
  );
  renderPage("/tickets/new");

  await userEvent.type(await screen.findByLabelText("Title"), "Printer on floor 3 jams");
  await userEvent.type(screen.getByLabelText("What happened?"), "Every second page jams.");
  await userEvent.selectOptions(screen.getByLabelText("Category"), "HARDWARE");
  await userEvent.click(screen.getByRole("button", { name: "Open ticket" }));

  expect(await screen.findByTestId("ticket-number")).toHaveTextContent("HD-004712");
  expect(sent).toEqual({
    title: "Printer on floor 3 jams",
    description: "Every second page jams.",
    category: "HARDWARE",
    priority: "NORMAL",
  });
});
