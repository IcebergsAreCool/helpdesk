-- Events on their way to Kafka, events this module has processed, and the
-- idempotency keys of the partner API.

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

create table idempotency_keys (
    client_id        text        not null,
    idempotency_key  text        not null,
    created_at       timestamptz not null,
    status           integer,
    location         text,
    media_type       text,
    body             text,
    primary key (client_id, idempotency_key)
);
