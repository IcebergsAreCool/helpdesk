-- What the database team does for each environment (Chapters 14 and 23):
-- one database, one schema and one user per module, each user limited to its
-- own schema, with that schema as its default. The Tickets module also uses
-- the pgvector extension, which lives in the public schema.
create database helpdesk;
\connect helpdesk

create extension if not exists vector;

create user helpdesk_tickets password 'local';
create schema tickets authorization helpdesk_tickets;
alter role helpdesk_tickets set search_path = tickets, public;

create user helpdesk_customers password 'local';
create schema customers authorization helpdesk_customers;
alter role helpdesk_customers set search_path = customers;

create user helpdesk_teams password 'local';
create schema teams authorization helpdesk_teams;
alter role helpdesk_teams set search_path = teams;

create user helpdesk_service_levels password 'local';
create schema service_levels authorization helpdesk_service_levels;
alter role helpdesk_service_levels set search_path = service_levels;

-- Nobody may create objects in public, so a module cannot leave tables
-- outside its schema by mistake.
revoke create on schema public from public;
