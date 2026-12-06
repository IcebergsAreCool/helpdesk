import type { TicketDetails } from "../tickets/hooks";

/** A ticket as the API returns it; each test changes what matters to it. */
export function aTicket(changes: Partial<TicketDetails> = {}): TicketDetails {
  return {
    id: "2f0c8d4e-4a7b-4c55-9a51-3c3d7f0e8a11",
    number: "HD-004711",
    title: "VPN is down",
    description: "Nobody can connect since 8:00.",
    category: "NETWORK",
    priority: "HIGH",
    status: "ASSIGNED",
    solution: null,
    customer: "acme",
    reporter: "contact-acme",
    team: "network",
    agent: "agent-0815",
    createdAt: "2026-11-02T08:15:00Z",
    serviceLevel: "ON_TRACK",
    comments: [],
    attachments: [],
    suggestion: null,
    actions: [],
    ...changes,
  };
}
