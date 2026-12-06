-- Copies of other modules' data, kept up to date from their events.
-- Each row remembers when its source changed; an older event never overwrites a newer row.

create table customer_contracts (
    customer_id  text        primary key,
    level        text        not null,
    changed_at   timestamptz not null
);

create table teams (
    team_id      text        primary key,
    changed_at   timestamptz not null
);

create table team_members (
    team_id      text        not null references teams (team_id) on delete cascade,
    user_id      text        not null,
    primary key (team_id, user_id)
);

create index team_members_by_user on team_members (user_id);

-- A team without rows here serves all customers.
create table team_customers (
    team_id      text        not null references teams (team_id) on delete cascade,
    customer_id  text        not null,
    primary key (team_id, customer_id)
);

create table service_level_statuses (
    ticket_id    uuid        primary key,
    status       text        not null,
    changed_at   timestamptz not null
);
