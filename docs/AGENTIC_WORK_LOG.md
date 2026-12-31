# Agentic engineering evidence
Fill this in while working. Concise; do not paste private chats or secrets.

## Plan and acceptance criteria
- 

## Agent interactions (at least 3 substantive examples)
| Task / prompt summary | Agent proposal | What I verified / rejected | Evidence (test / command / commit) |
|---|---|---|---|
| CW-01: review login credential verification | Use the injected PasswordEncoder to verify the stored hash before issuing a token. | Confirmed the starter omitted the check and reproduced HTTP 200 for a wrong password. | LoginControllerTest covers valid, wrong and unknown credentials. |

## Decision / trade-off log
| Decision | Alternatives | Why | Risk / mitigation |
|---|---|---|---|
| Verify passwords before token issuance | Username-only lookup | Prevents issuing tokens for incorrect passwords. | Return the same generic 401 for unknown users and wrong passwords. |

## Test and performance evidence
- `mvn -pl auth-service -Dtest=LoginControllerTest test` passed 3 controller unit tests using real BCrypt and mocked repository/token service in an isolated local build.
- HTTP and MongoDB integration coverage remains to be added with the broader regression suite.
- Continue with CW-02 and add HTTP-level authentication and authorization tests.
