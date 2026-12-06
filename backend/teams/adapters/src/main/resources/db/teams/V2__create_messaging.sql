-- Events on their way to Kafka, and events this module has processed.

create table outbox (
    position     bigint      generated always as identity primary key,
    event_id     uuid        not null,
    topic        text        not null,
    message_key  text        not null,
    payload      jsonb       not null,
    traceparent  text,
    created_at   timestamptz not null,
    published_at timestamptz
);

create index outbox_unpublished on outbox (position) where published_at is null;

create table processed_events (
    consumer     text        not null,
    event_id     uuid        not null,
    processed_at timestamptz not null,
    primary key (consumer, event_id)
);
