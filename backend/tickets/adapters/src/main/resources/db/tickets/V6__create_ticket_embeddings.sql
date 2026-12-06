-- Embeddings of solved tickets, for the search for similar tickets.
-- The extension pgvector is installed by the database team (in development,
-- by the init script of Dev Services), because the module's user may not.

create table ticket_embeddings (
    ticket_id  uuid         primary key references tickets (id),
    model      text         not null,
    embedding  vector(1024) not null
);

create index ticket_embeddings_by_similarity
    on ticket_embeddings using hnsw (embedding vector_cosine_ops);
