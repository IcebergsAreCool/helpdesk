# 7. The React app logs in through the backend

Status: accepted

## Context

A single-page app can log in as a public OpenID Connect client and hold the
access token itself. Then every script on the page, including a compromised
dependency, can read the token and use it elsewhere.

## Decision

The backend is the OpenID Connect client for the browser. Quarkus OIDC runs
the code flow, keeps the tokens, and gives the browser only an encrypted,
HTTP-only, same-site session cookie. The frontend and the API are served
under the same address, so the cookie needs no cross-site settings. REST
clients of partners and MCP clients send access tokens; the MCP path has
its own service tenant, so a missing token is answered with 401 and the
protected resource metadata, not with a redirect to the login.

## Consequences

No token is ever visible to the browser's scripts. The frontend cannot call
other APIs with the user's token; it goes through the backend. An expired
session needs a new login through a redirect, which the frontend handles in
one place. The session cookie is large, so proxies need larger header
buffers.
