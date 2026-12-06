import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { expect, test } from "vitest";
import { problem, server } from "../test/server";
import { renderPage } from "../test/TestProviders";
import { aTicket } from "../test/tickets";
import type { TicketDetails } from "./hooks";

function serve(ticket: TicketDetails, version = '"3"') {
  server.use(
    http.get(`/api/tickets/${ticket.number}`, () => HttpResponse.json(ticket, { headers: { ETag: version } })),
  );
}

test("shows a form for each action the core lists, and no other", async () => {
  serve(aTicket({ actions: ["comment", "attach"] }));
  renderPage("/tickets/HD-004711");

  expect(await screen.findByRole("button", { name: "Add comment" })).toBeVisible();
  expect(screen.getByRole("button", { name: "Add file" })).toBeVisible();
  expect(screen.queryByRole("button", { name: "Resolve" })).not.toBeInTheDocument();
  expect(screen.queryByRole("button", { name: "Add and wait for the customer" })).not.toBeInTheDocument();
  expect(screen.queryByLabelText("Internal, only for the helpdesk")).not.toBeInTheDocument();
  expect(screen.queryByRole("heading", { name: "Similar solved tickets" })).not.toBeInTheDocument();
});

test("an agent working on the ticket may resolve it and wait for the customer", async () => {
  serve(aTicket({ actions: ["attach", "comment", "comment-internally", "resolve", "wait-for-customer"] }));
  renderPage("/tickets/HD-004711");

  expect(await screen.findByRole("button", { name: "Resolve" })).toBeVisible();
  expect(screen.getByRole("button", { name: "Add and wait for the customer" })).toBeVisible();
  expect(screen.getByLabelText("Internal, only for the helpdesk")).toBeVisible();
});

test("resolving sends the version the user saw", async () => {
  let ifMatch: string | null = null;
  serve(aTicket({ actions: ["resolve"] }), '"3"');
  server.use(
    http.post("/api/tickets/HD-004711/resolve", ({ request }) => {
      ifMatch = request.headers.get("If-Match");
      return new HttpResponse(null, { status: 204, headers: { ETag: '"4"' } });
    }),
  );
  renderPage("/tickets/HD-004711");

  await userEvent.type(await screen.findByLabelText("Solution"), "Restarted the VPN gateway.");
  await userEvent.click(screen.getByRole("button", { name: "Resolve" }));

  await screen.findByRole("button", { name: "Resolve" });
  expect(ifMatch).toBe('"3"');
});

test("a change by someone else is reported, with a way to reload", async () => {
  serve(aTicket({ actions: ["resolve"] }));
  server.use(
    http.post("/api/tickets/HD-004711/resolve", () =>
      problem({
        type: "https://helpdesk.example.com/problems/changed-in-the-meantime",
        title: "Changed in the meantime",
        status: 412,
      }),
    ),
  );
  renderPage("/tickets/HD-004711");

  await userEvent.type(await screen.findByLabelText("Solution"), "Restarted the VPN gateway.");
  await userEvent.click(screen.getByRole("button", { name: "Resolve" }));

  expect(await screen.findByText("This ticket was changed in the meantime.")).toBeVisible();
  expect(screen.getByRole("button", { name: "Reload" })).toBeVisible();
});

test("a ticket the user may not see looks like one that does not exist", async () => {
  server.use(
    http.get("/api/tickets/HD-000001", () =>
      problem({
        type: "https://helpdesk.example.com/problems/ticket-not-found",
        title: "Not found",
        status: 404,
        detail: "There is no ticket HD-000001 that you may see.",
      }),
    ),
  );
  renderPage("/tickets/HD-000001");

  expect(await screen.findByText("This ticket does not exist or is not visible to you.")).toBeVisible();
});

test("an unexpected error shows the trace ID to quote to support", async () => {
  server.use(
    http.get("/api/tickets/HD-004711", () =>
      problem({
        type: "https://helpdesk.example.com/problems/internal-error",
        title: "Internal error",
        status: 500,
        traceId: "4bf92f3577b34da6a3ce929d0e0e4736",
      }),
    ),
  );
  renderPage("/tickets/HD-004711");

  expect(await screen.findByText("4bf92f3577b34da6a3ce929d0e0e4736")).toBeVisible();
});

test("internal comments are marked as such", async () => {
  serve(aTicket({
    comments: [
      { author: "agent-0815", authorKind: "AGENT", text: "Looks like their firewall.", writtenAt: "2026-11-02T08:30:00Z", internal: true },
    ],
  }));
  renderPage("/tickets/HD-004711");

  expect(await screen.findByText("Looks like their firewall.")).toBeVisible();
  expect(screen.getByText("Internal")).toBeVisible();
});
