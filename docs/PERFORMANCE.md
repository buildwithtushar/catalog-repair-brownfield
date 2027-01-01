# Search performance evidence

## Method

The benchmark runs 5 warm-ups followed by 60 sequential searches for
`Item 0`, category `TOOLS`, page 0, size 20. Each response contained
20 items and reported 15,686 matches. The collection contained 50,007
documents. The benchmark measures HTTP round trips and response parsing.

The reported baseline came from the candidate's run of the starter
implementation using the script's default URLs. The exact environment
variables and Python version of that run were not recorded.

## Results

| Run | p50 ms | p95 ms | max ms |
|---|---:|---:|---:|
| Before, candidate-reported default URLs | 2204.69 | 2373.25 | 3005.44 |
| After, default localhost URLs | 2064.74 | 2095.85 | 2163.95 |
| After, explicit 127.0.0.1 URLs | 23.11 | 55.08 | 71.61 |

Both after runs used 60 measured requests and 5 warm-ups. The default URL
p95 improved by about 11.7% against the reported baseline. The explicit
IPv4 run met the 200 ms diagnostic target. There is no IPv4 baseline, so
the IPv4 result is not used to calculate a before/after speedup.

On this Windows host, a Python socket connection to localhost took
approximately 2032 ms and resolved IPv6 before IPv4. A connection to
127.0.0.1 took approximately 2 ms. The default localhost benchmark
therefore still missed the target. This host-specific connection delay
is included in the HTTP measurements.

## Reproduce

Run from the repository root with Compose running.

~~~powershell
python scripts/benchmark.py --query "Item 0" --category TOOLS --runs 60 --warmup 5
~~~

For a separate direct-IPv4 diagnostic run on Windows

~~~powershell
$env:AUTH_URL = "http://127.0.0.1:8081"
$env:CATALOG_URL = "http://127.0.0.1:8082"
python scripts/benchmark.py --query "Item 0" --category TOOLS --runs 60 --warmup 5
Remove-Item Env:AUTH_URL,Env:CATALOG_URL
~~~

## Query plans and trade-offs

The host reported an Intel Core Ultra 5 125H, 14 cores, 18 logical
processors and 16,573,128,704 bytes of RAM. Docker server was 29.10.2
and MongoDB was 7.0.50.

An executionStats explain of the matching page query used
`active_category_name_id`. It returned 20 documents after examining
20 keys and 20 documents in 1 ms. The equivalent count aggregation
used an index scan, examined 15,686 keys and zero documents in 11 ms.
These are individual MongoDB measurements, not HTTP percentiles.

The `active_name_id` index supports searches without a category.
The `active_category_name_id` index supports exact category filtering.
Both add storage and write overhead. Exact totals still require scanning
matching index entries. Deep offsets require skipping earlier entries,
so their cost grows with the offset. The API caps the page number and
page size. Count and page are separate reads and can differ briefly
if visibility changes concurrently.

## Integration verification

The catalog suite passed 26 cases, including two real-MongoDB tests.
To opt in to the integration tests against the local Compose MongoDB

~~~powershell
$env:CATALOG_MONGO_TEST_URI = "mongodb://127.0.0.1:27017"
mvn -pl catalog-service test
Remove-Item Env:CATALOG_MONGO_TEST_URI
~~~

The integration tests create and remove a randomly named
`catalog_test_` database. Use a local test MongoDB instance only.
~~~
