# Suggestions fail

**Alert:** more than half of the calls to the language model failed in the
last hour. Agents receive no triage suggestions; everything else works,
because a failed call only means "no suggestion" (Chapter 19). This alert
creates a ticket for the team and does not call anyone.

## Look first

Search the logs for `errorCode="HD-AI-001"`. The message says whether the
call timed out after 20 seconds or the gateway answered with an error.

## Usual causes

| Cause | What to do |
| --- | --- |
| The AI gateway or the model behind `helpdesk-triage` is down | Check the AI platform team's status page; nothing else to do |
| The gateway refuses the helpdesk's key, after a rotation | Check that the secret `helpdesk-ai-gateway` holds the current key |
| The answers no longer match the expected format, after a model change | The fallback catches it; tell the AI platform team, and run the evaluation set against the new model |
