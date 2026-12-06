-- A model's checked suggestion for a ticket, and the agent's review of it.

create table triage_suggestions (
    ticket_id          uuid        primary key references tickets (id),
    category           text,
    priority           text,
    team_id            text,
    summary            text,
    category_decision  text,
    priority_decision  text,
    team_decision      text,
    reviewed_by        text,
    reviewed_at        timestamptz
);
