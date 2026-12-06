import { http, HttpResponse } from "msw";
import { setupServer } from "msw/node";
import type { Problem } from "../api/problems";

/** Answers the app's requests in component tests. Each test adds the answers it needs. */
export const server = setupServer(
  http.get("/api/me", () =>
    HttpResponse.json({
      id: "contact-acme",
      name: "Anna Acme",
      organization: "acme",
      permissions: ["ticket:create", "ticket:read", "ticket:comment", "ticket:reopen"],
    }),
  ),
);

/** An answer with Problem Details, as the backend sends it. */
export function problem(body: Problem) {
  return HttpResponse.json(body, { status: body.status, headers: { "Content-Type": "application/problem+json" } });
}
