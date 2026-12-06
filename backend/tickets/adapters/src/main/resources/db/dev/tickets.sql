-- Runs once when Dev Services create the database, in development and tests.
-- In production, the database team does the same when it creates the
-- module's user: the pgvector extension, and the module's schema as the
-- user's default, so that native SQL finds the module's tables.
create extension if not exists vector;
alter role current_user set search_path = tickets, public;
