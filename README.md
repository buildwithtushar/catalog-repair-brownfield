# Catalog repair

A local Java, MongoDB and React catalog repair exercise. The services
implement authenticated product search and admin visibility updates.

## Run locally

Install Docker Desktop with Compose, then run from the repository root

~~~powershell
docker compose up --build -d
docker compose ps
~~~

Open http://localhost:5173. Auth listens on port 8081 and catalog on
8082. MongoDB is bound to loopback on port 27017. The initial seed
contains 50,007 products. Local training accounts are listed in
the table below.

| Username | Local training password | Role |
|---|---|---|
| viewer | ViewerDemo123! | VIEWER |
| admin | AdminDemo123! | ADMIN |

Use `docker compose logs -f catalog-service` to inspect backend logs.
Stop the stack with `docker compose down`. This preserves the MongoDB
volume. Removing the volume deletes local data, so only use
`docker compose down -v` when a full local reset is intended.

## Tests

Use JDK 21 and Maven 3.9 or later for Java tests

~~~powershell
mvn test
~~~

The real-MongoDB Java tests are opt-in. With Compose running

~~~powershell
$env:CATALOG_MONGO_TEST_URI = "mongodb://127.0.0.1:27017"
mvn test
Remove-Item Env:CATALOG_MONGO_TEST_URI
~~~

The integration tests create and remove a randomly named temporary
database. Use only a local test MongoDB instance.

For browser and real HTTP tests use Node 22 and the running Compose
stack

~~~powershell
Set-Location frontend
npm.cmd ci
npm.cmd run build
npx.cmd playwright install chromium
npm.cmd run test:e2e
Set-Location ..
~~~

The stack tests temporarily hide and restore FIX-007. They require it
to be active initially and run serially. If a test process is forcibly
terminated, restore the fixture through the admin visibility API before
rerunning. Tests only accept loopback URLs. If Compose uses a custom
JWT_SECRET, set the same local environment variable for the expired
token test. Never commit a real signing key.

## Performance

~~~powershell
python scripts/benchmark.py --query "Item 0" --category TOOLS --runs 60 --warmup 5
~~~

See [performance evidence](docs/PERFORMANCE.md) for the baseline,
IPv4 diagnostic, explain plans and Windows localhost caveat.

## Review evidence

- [Issue resolution matrix](docs/ISSUES.md)
- [Design decisions](docs/DECISIONS.md)
- [Agent-assisted work log](docs/AGENTIC_WORK_LOG.md)
- [Specification](docs/SPEC.md)

The stack and signing keys are for local training only. The development
dependency audit has outstanding advisories documented in DECISIONS.md.
