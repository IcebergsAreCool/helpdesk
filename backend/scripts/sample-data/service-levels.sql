-- Invented clocks, running, paused, and stopped, and the copies of contract terms.
set search_path = service_levels;

insert into contract_terms (customer_id, zone, opens, closes, working_days, holidays, targets, changed_at) values
    ('acme', 'Europe/Berlin', '08:00', '18:00', '{MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY}',
     '{2026-12-25,2026-12-26}',
     '{"CRITICAL": {"response": "PT1H", "resolution": "PT4H"}, "HIGH": {"response": "PT2H", "resolution": "PT8H"},
       "NORMAL": {"response": "PT4H", "resolution": "P2D"}, "LOW": {"response": "P1D", "resolution": "P5D"}}',
     '2026-10-01T08:00:00Z');

insert into clocks (ticket_id, customer_id, priority, started_at, pauses, responded_at, stopped_at, reported, version) values
    ('00000000-0000-4000-8000-000000000001', 'acme', 'HIGH', '2026-11-02T08:05:00Z', '[]', null, null, '{}', 0),
    ('00000000-0000-4000-8000-000000000002', 'acme', 'NORMAL', '2026-11-02T09:00:00Z', '[]',
     '2026-11-02T10:00:00Z', null, '{RESPONSE_AT_RISK}', 2),
    ('00000000-0000-4000-8000-000000000004', 'acme', 'LOW', '2026-11-04T09:00:00Z', '[]',
     '2026-11-04T10:00:00Z', '2026-11-04T11:00:00Z', '{}', 3);
