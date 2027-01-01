# Design decisions (candidate to complete)
Summarize the selected architecture, request flow, boundaries, security model, index/query
strategy, error handling, React state strategy, test pyramid, alternatives and production gaps.
Include a small diagram if useful. This is an assignment, not a production deployment.

## CW-08 search queries

Search uses an escaped, anchored literal prefix against the stored
lowercase nameKey. MongoDB applies active and category predicates,
nameKey and ID ordering, skip and limit. A separate count preserves
the exact total. Compound indexes support searches with and without
a category. Index creation runs at catalog startup.

The count and page are separate reads, so concurrent visibility
updates may briefly change the total between reads. Deep skip and
exact count can still scan many index entries. See PERFORMANCE.md
for measured plans, latency and the Windows localhost diagnostic.

## CW-09 search interactions

The search hook debounces query text by 300 ms and resets the page
when the query or category changes. Each request has an abort signal
and a local ownership guard so obsolete responses and cleanup cannot
change the current result or loading state. A 401 clears the session.
Other failures remain visible through an alert.
