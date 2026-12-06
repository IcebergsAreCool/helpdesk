-- The ticket aggregate: the ticket, its comments, and its attachments.

create table tickets (
    id             uuid        primary key,
    number         text        not null unique,
    customer_id    text        not null,
    reporter_id    text        not null,
    title          text        not null,
    description    text        not null,
    category       text        not null,
    priority       text        not null,
    state          text        not null,
    team_id        text,
    agent_id       text,
    waiting_since  timestamptz,
    resolved_at    timestamptz,
    solution       text,
    closed_at      timestamptz,
    created_at     timestamptz not null,
    version        bigint      not null,
    constraint resolved_ticket_has_solution
        check (state not in ('RESOLVED', 'CLOSED') or solution is not null),
    constraint assigned_ticket_has_agent
        check (state = 'NEW' or (team_id is not null and agent_id is not null))
);

create index tickets_by_customer on tickets (customer_id, state, created_at);
create index tickets_by_team on tickets (team_id, state, created_at);
create index tickets_by_resolution on tickets (resolved_at) where state = 'RESOLVED';
create sequence ticket_numbers;

create table comments (
    id           uuid        primary key,
    ticket_id    uuid        not null references tickets (id),
    position     integer     not null,
    author_id    text        not null,
    author_kind  text        not null,
    text         text        not null,
    internal     boolean     not null,
    created_at   timestamptz not null,
    unique (ticket_id, position)
);

create table attachments (
    storage_key  text        primary key,
    ticket_id    uuid        not null references tickets (id),
    position     integer     not null,
    name         text        not null,
    content_type text        not null,
    size         bigint      not null,
    sha256       text        not null,
    added_by     text        not null,
    added_at     timestamptz not null,
    unique (ticket_id, position)
);
