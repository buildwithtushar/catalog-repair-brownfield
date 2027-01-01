# Agentic engineering evidence
This log records agent proposals and verification evidence without private transcripts.

## Plan and acceptance criteria
- Preserve the API contract, enforce authorization and keep search bounded.
- Verify the ten tickets with unit, real MongoDB, HTTP and browser tests.
- Record performance and unresolved limitations in the review documents.

## Agent interactions (at least 3 substantive examples)
| Task / prompt summary | Agent proposal | What I verified / rejected | Evidence (test / command / commit) |
|---|---|---|---|
| CW-01: review login credential verification | Use the injected PasswordEncoder to verify the stored hash before issuing a token. | Confirmed the starter omitted the check and reproduced HTTP 200 for a wrong password. | LoginControllerTest covers valid, wrong and unknown credentials. |
| CW-02: review visibility authorization | Restrict PATCH visibility to ADMIN and retain read access for VIEWER and ADMIN. | Checked security matcher order and verified denied requests never reach the service. | CatalogAuthorizationTest: 3 tests passed. |
| CW-03: review inactive search results | Filter inactive products before pagination and total calculation. | Checked that both items and totals use the filtered list. | CatalogVisibilityTest: 3 tests passed. |
| CW-04: review literal name matching | Normalize the query with trim and Locale.ROOT, then compare against nameKey. | Verified metacharacters remain literal and padded mixed-case input matches. | CatalogNameSearchTest: 3 tests passed. |
| CW-05: review category filtering | Validate trimmed input against an exact, case-sensitive allowlist. | Verified invalid values are rejected before accessing Mongo and name/category filters combine. | CatalogCategoryTest: 5 cases passed. |
| CW-06: review pagination and bounds | Validate page, size and trimmed query length before search; use page times size as the offset. | Verified first, next and empty pages, boundary errors and nonnumeric HTTP parameters. | CatalogPaginationTest: 8 cases passed. |
| CW-07: review ordering | Sort by nameKey and then ID before pagination. | Checked duplicate names with conflicting prices and repeated page requests. | CatalogOrderingTest passed. |
| CW-08: review search scalability | Move filtering, sorting and pagination to MongoDB with compound indexes. | Checked literal matching and stable ordering with real MongoDB. Reviewed the separate count cost and localhost connection delay. | 26 catalog cases passed, including 2 real-MongoDB cases. |
| CW-09: review search interactions | Debounce query changes, abort obsolete requests and guard state updates. | Verified delayed responses, page reset and expired sessions with Playwright. | 6 browser tests passed using Node 22 and local Chrome. |
| CW-10: review regression gaps | Exercise real signed tokens and browser journeys against the local stack. | Verified invalid and expired tokens, role enforcement and fixture restoration. | 13 Playwright tests and 29 Java cases passed with MongoDB enabled. |

## Decision / trade-off log
| Decision | Alternatives | Why | Risk / mitigation |
|---|---|---|---|
| Verify passwords before token issuance | Username-only lookup | Prevents issuing tokens for incorrect passwords. | Return the same generic 401 for unknown users and wrong passwords. |
| Enforce role at the security filter | Rely on hidden UI controls | Direct API calls must enforce authorization. | Viewer receives 403; unauthenticated requests receive 401. |
| Filter active products in the existing search pipeline | Rewrite search and indexing now | Small change isolates CW-03. | Full collection reads remain for CW-08. |
| Compare normalized string prefixes | Escape a regex | Existing nameKey supports literal matching directly. | Database-side search remains tracked under CW-08. |
| Validate category on the server | Trust the dropdown or use substring matching | Direct API requests must enforce the same contract. | Invalid categories return 400. |
| Validate bounds before search | Clamp invalid values silently | The API contract requires 400 for invalid input. | Bounded values also prevent offset overflow. |
| Use ID as the name tie-breaker | Sort by price | Unique IDs provide deterministic ordering for equal names. | MongoDB-side sorting remains tracked under CW-08. |
| Keep exact totals | Return approximate totals | The API requires exact matching counts. | Index scans still have a cost, especially for broad queries. |
| Guard request ownership as well as abort | Abort alone | An obsolete response or finally handler must not update current state. | Delayed-response browser test covers the visible result. |
| Keep live tests local and restore visibility | Mutate fixtures without cleanup | Repeated tests must preserve the seeded state. | A loopback guard and finally cleanup protect the fixture. |

## Test and performance evidence
- `mvn -pl auth-service -Dtest=LoginControllerTest test` passed 3 controller unit tests using real BCrypt and mocked repository/token service in an isolated local build.
- HTTP and MongoDB integration coverage remains to be added with the broader regression suite.
- `mvn -pl catalog-service -Dtest=CatalogAuthorizationTest test` passed 3 MVC security tests in an isolated build. Mock JWTs cover role authorization; malformed and missing tokens are rejected.
- Local Docker API probe: viewer PATCH 403, missing/invalid token 401, admin PATCH to a nonexistent product 404. No product data was modified.
- CW-03: CatalogVisibilityTest and CatalogAuthorizationTest passed (6 tests) in an isolated Maven build. Local Docker API checks returned zero hidden matches for VIEWER and ADMIN; active Alpha results remained visible. Pagination remains tracked under CW-06.
- CW-04: CatalogNameSearchTest, CatalogVisibilityTest and CatalogAuthorizationTest passed (9 tests) in an isolated Maven build. Query length validation remains tracked under CW-06.
- Local Docker API verification for CW-04 returned FIX-005 for A+B, zero matches for .*, and identical results for padded mixed-case ALPHA and alpha. Used page=-1 to inspect items while CW-06 remains open.
- CW-05: category, name, visibility and authorization tests passed (14 cases) in an isolated Maven build.
- CW-06: 23 catalog tests passed in an isolated Maven build, including 8 pagination and validation cases. HTTP parameter conversion was checked with MockMvc.
- Local Docker API: Alpha page 0 returned 2 items, page 1 returned 1, and page 1000 returned 0 with unchanged total. Negative/oversized bounds, nonnumeric size and 81-character query returned 400.
- CW-07: 24 catalog tests passed in an isolated Maven build, including name/ID ordering and pagination regression coverage.
- CW-07 local Docker API: Alpha page 0 returned FIX-002/FIX-003, page 1 returned FIX-007; repeating page 0 preserved order. Duplicate-name tie-breaking is covered by the unit test using synthetic fixtures.
- CW-08: 26 catalog tests passed, including real MongoDB pagination and literal-prefix checks. Local API checks confirmed hidden products and invalid categories remain rejected. See PERFORMANCE.md for both benchmark routes and explain results.
- CW-09: Vite production build passed. Six Playwright tests passed using Node 22 and installed Chrome, including debounce, query/category page reset, delayed responses, 401 and 403 handling. The local Compose frontend was rebuilt.
- npm audit reported three pre-existing development dependency advisories: Vite critical, Playwright high and @playwright/test high. Dependency upgrades remain outstanding.
- CW-10: full Maven suite passed 29 cases with real MongoDB enabled. All 13 Playwright tests passed against local Compose using Node 22 and installed Chrome. Live tests cover signed, tampered and expired JWTs, role enforcement, search and admin hide/restore.
