-- Runs once when Dev Services create the database, in development and tests.
-- In production, the database team does the same when it creates the
-- module's user: the module's schema becomes the user's default, so that
-- native SQL finds the module's tables.
alter role current_user set search_path = service_levels;
