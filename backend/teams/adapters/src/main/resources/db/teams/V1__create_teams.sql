-- Teams, the assignment of tickets to their agents, and escalations.

create table teams (
    id         text     primary key,
    name       text     not null,
    skills     text[]   not null,
    members    text[]   not null,
    -- empty: the team serves all customers
    customers  text[]   not null,
    version    bigint   not null
);

create table assignments (
    ticket_id    uuid     primary key,
    customer_id  text     not null,
    category     text     not null,
    team_id      text     not null,
    agent_id     text     not null,
    open         boolean  not null
);

create index assignments_open_by_agent on assignments (agent_id) where open;

create table escalations (
    id           bigint      generated always as identity primary key,
    ticket_id    uuid        not null,
    team_id      text        not null,
    agent_id     text        not null,
    deadline     text        not null,
    missed       boolean     not null,
    occurred_at  timestamptz not null
);

create index escalations_by_team on escalations (team_id, occurred_at desc);
