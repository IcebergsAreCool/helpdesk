-- Invented tickets in every state, with comments, an attachment, a suggestion,
-- and the local copies of other modules' data.
set search_path = tickets, public;

insert into customer_contracts (customer_id, level, changed_at) values
    ('acme', 'PREMIUM', '2026-10-01T08:00:00Z'),
    ('globex', 'STANDARD', '2026-10-01T08:00:00Z');

insert into teams (team_id, changed_at) values
    ('network', '2026-10-01T08:00:00Z'),
    ('collaboration', '2026-10-01T08:00:00Z');
insert into team_members (team_id, user_id) values
    ('network', 'agent-0815'),
    ('network', 'lead-network'),
    ('collaboration', 'agent-4711');
insert into team_customers (team_id, customer_id) values
    ('network', 'acme');

insert into tickets (id, number, customer_id, reporter_id, title, description, category, priority, state,
                     team_id, agent_id, waiting_since, resolved_at, solution, closed_at, created_at, version) values
    ('00000000-0000-4000-8000-000000000001', 'HD-900001', 'acme', 'contact-acme', 'VPN is down',
     'Nobody in the Hamburg office can connect since 8:00.', 'NETWORK', 'HIGH', 'NEW',
     null, null, null, null, null, null, '2026-11-02T08:05:00Z', 0),
    ('00000000-0000-4000-8000-000000000002', 'HD-900002', 'acme', 'contact-acme', 'Printer jams',
     'The printer on floor 3 jams on every second page.', 'HARDWARE', 'NORMAL', 'ASSIGNED',
     'network', 'agent-0815', null, null, null, null, '2026-11-02T09:00:00Z', 2),
    ('00000000-0000-4000-8000-000000000003', 'HD-900003', 'globex', 'contact-globex', 'Outlook does not start',
     'Since the update this morning, Outlook stops right after the start.', 'SOFTWARE', 'NORMAL',
     'WAITING_FOR_CUSTOMER', 'collaboration', 'agent-4711', '2026-11-03T10:00:00Z', null, null, null,
     '2026-11-03T08:30:00Z', 3),
    ('00000000-0000-4000-8000-000000000004', 'HD-900004', 'acme', 'contact-acme', 'Password expired',
     'I cannot log in to the time tracking.', 'ACCOUNT', 'LOW', 'RESOLVED',
     'network', 'agent-0815', null, '2026-11-04T11:00:00Z', 'Reset the password and sent a new one.', null,
     '2026-11-04T09:00:00Z', 2),
    ('00000000-0000-4000-8000-000000000005', 'HD-900005', 'globex', 'contact-globex', 'Wi-Fi drops',
     'The guest Wi-Fi drops every few minutes.', 'NETWORK', 'NORMAL', 'CLOSED',
     'collaboration', 'agent-4711', null, '2026-10-20T15:00:00Z', 'Replaced the access point.',
     '2026-11-03T15:00:00Z', '2026-10-19T09:00:00Z', 3);

insert into comments (id, ticket_id, position, author_id, author_kind, text, internal, created_at) values
    ('00000000-0000-4000-8000-000000000101', '00000000-0000-4000-8000-000000000002', 0, 'agent-0815', 'AGENT',
     'I will look at it this afternoon.', false, '2026-11-02T10:00:00Z'),
    ('00000000-0000-4000-8000-000000000102', '00000000-0000-4000-8000-000000000002', 1, 'agent-0815', 'AGENT',
     'Probably the fuser unit.', true, '2026-11-02T10:05:00Z'),
    ('00000000-0000-4000-8000-000000000103', '00000000-0000-4000-8000-000000000003', 0, 'agent-4711', 'AGENT',
     'Which version of Outlook do you use?', false, '2026-11-03T10:00:00Z');

insert into attachments (storage_key, ticket_id, position, name, content_type, size, sha256, added_by, added_at) values
    ('tickets/00000000-0000-4000-8000-000000000002/sample-jam', '00000000-0000-4000-8000-000000000002', 0,
     'jam.png', 'image/png', 68, 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855',
     'contact-acme', '2026-11-02T09:01:00Z');

insert into service_level_statuses (ticket_id, status, changed_at) values
    ('00000000-0000-4000-8000-000000000002', 'AT_RISK', '2026-11-02T12:00:00Z');

insert into triage_suggestions (ticket_id, category, priority, team_id, summary,
                                category_decision, priority_decision, team_decision, reviewed_by, reviewed_at) values
    ('00000000-0000-4000-8000-000000000001', 'NETWORK', 'HIGH', 'network', 'The VPN in Hamburg is down.',
     null, null, null, null, null),
    ('00000000-0000-4000-8000-000000000002', 'HARDWARE', 'NORMAL', 'network', 'A printer jams.',
     'ACCEPTED', 'ACCEPTED', 'ACCEPTED', 'agent-0815', '2026-11-02T09:30:00Z');

insert into audit_entries (occurred_at, user_id, organization, channel, acting_client, action, ticket_number) values
    ('2026-11-02T08:05:00Z', 'contact-acme', 'acme', 'WEB', null, 'ticket.created', 'HD-900001'),
    ('2026-11-04T11:00:00Z', 'agent-0815', null, 'MCP', 'assistant-desktop', 'ticket.resolved', 'HD-900004');

select setval('ticket_numbers', 900005);
