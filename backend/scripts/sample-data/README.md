# Sample data for the migration check

`check-migrations.sh` loads these files after the migrations of the last
release, and then runs the migrations of the current commit on top. A
migration that only works on an empty table fails there, not in production
(Chapters 20 and 22).

Each file fits the schema of the commit it belongs to. The check takes the
files from the release, so a pull request that changes a table also changes
the matching file here: the next release's check will load it. The data is
invented; never copy rows from production into these files.
