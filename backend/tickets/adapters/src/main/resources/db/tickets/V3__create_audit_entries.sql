-- One row per action on a ticket, written in the same transaction as the action.

create table audit_entries (
    id             bigint      generated always as identity primary key,
    occurred_at    timestamptz not null,
    user_id        text        not null,
    organization   text,
    channel        text        not null,
    acting_client  text,
    action         text        not null,
    ticket_number  text        not null
);

create index audit_entries_by_ticket on audit_entries (ticket_number, occurred_at);
