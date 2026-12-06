# Object storage unreachable

**Rule:** `helpdesk-storage-unreachable`, five entries with
`errorCode="HD-STORE-001"` within five minutes. Files cannot be uploaded or
downloaded. Tickets, comments, and everything else keep working.

## Look first

The log entry contains the S3 client's exception, with the status code from
the storage.

## Usual causes

| Status | Cause | What to do |
| --- | --- | --- |
| 403 | The access key was rotated, but the secret `helpdesk-s3` was not | Update the secret and restart the pods |
| 404 `NoSuchBucket` | The bucket is missing in this environment | Check the storage team's Terraform for `helpdesk-tickets-attachments` |
| Timeouts | The storage or the network is down | Check the storage team's status page |

An upload that failed left no record behind: the file is stored before its
record, and the nightly job removes files without a record.
