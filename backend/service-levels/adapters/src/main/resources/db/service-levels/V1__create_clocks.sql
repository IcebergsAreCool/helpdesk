-- The service-level clock of each ticket, and the copy of each customer's contract terms.

create table clocks (
    ticket_id     uuid        primary key,
    customer_id   text        not null,
    priority      text        not null,
    started_at    timestamptz not null,
    -- [{"from": "...", "until": "..." or null}]
    pauses        jsonb       not null,
    responded_at  timestamptz,
    stopped_at    timestamptz,
    reported      text[]      not null,
    version       bigint      not null
);

create index clocks_running on clocks (ticket_id) where stopped_at is null;

create table contract_terms (
    customer_id   text        primary key,
    zone          text        not null,
    opens         time        not null,
    closes        time        not null,
    working_days  text[]      not null,
    holidays      date[]      not null,
    -- {"CRITICAL": {"response": "PT1H", "resolution": "PT4H"}, ...}
    targets       jsonb       not null,
    changed_at    timestamptz not null
);
