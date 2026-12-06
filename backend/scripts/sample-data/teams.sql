-- Invented teams, assignments, and an escalation.
set search_path = teams;

insert into teams (id, name, skills, members, customers, version) values
    ('network', 'Network', '{NETWORK,HARDWARE,ACCOUNT}', '{agent-0815,lead-network}', '{acme}', 2),
    ('collaboration', 'Collaboration tools', '{SOFTWARE,NETWORK}', '{agent-4711}', '{}', 1);

insert into assignments (ticket_id, customer_id, category, team_id, agent_id, open) values
    ('00000000-0000-4000-8000-000000000002', 'acme', 'HARDWARE', 'network', 'agent-0815', true),
    ('00000000-0000-4000-8000-000000000003', 'globex', 'SOFTWARE', 'collaboration', 'agent-4711', true),
    ('00000000-0000-4000-8000-000000000004', 'acme', 'ACCOUNT', 'network', 'agent-0815', false);

insert into escalations (ticket_id, team_id, agent_id, deadline, missed, occurred_at) values
    ('00000000-0000-4000-8000-000000000002', 'network', 'agent-0815', 'RESPONSE', false, '2026-11-02T12:00:00Z');
