# Design decisions

## Architecture

The React and Bootstrap UI calls the auth and catalog services through
the Vite proxy. Auth verifies BCrypt hashes and issues a short-lived
HS256 JWT with a server-derived role. Catalog validates the issuer,
signature and expiry, then enforces viewer/admin permissions on the
server. Both services use separate MongoDB databases in the local stack.

## Search

The service validates inputs before querying. A normalized, escaped
literal prefix is matched against nameKey. MongoDB filters active
products and optional exact category, sorts by nameKey and ID, and
applies skip and limit. Two compound indexes support queries with and
without a category. A separate count provides exact totals.

Count and page are separate reads. Concurrent visibility changes can
temporarily affect consistency between them. Deep offsets and exact
counts still scan index entries. See PERFORMANCE.md for measured plans
and the localhost connection limitation.

## Browser state

Query text is debounced by 300 ms. Query and category changes reset
the page. AbortController and a request ownership guard prevent stale
responses from updating results or loading state. A 401 clears the
in-memory session. Other errors are shown in an accessible alert.

## Verification

Java tests cover validation, authorization and search logic. Optional
MongoDB tests use a randomly named temporary database. Playwright
covers real HTTP authentication and permissions, browser journeys,
and controlled delayed responses. Stack tests restore their local
visibility fixture in a finally block.

## Scope and limitations

The Compose stack is local training infrastructure. Production would
require managed secrets, TLS, authenticated MongoDB, rate limits and
operational monitoring. The development dependency audit reported
Vite and Playwright advisories. Dependency upgrades remain outstanding
and should be verified separately for compatibility.
