# Capstone brief: Black Friday readiness for ShopLite

**From:** Head of E-commerce, ShopLite
**To:** the performance team (you)
**Date:** 16 November 2026. Black Friday is Friday 27 November 2026.

## 1. The question
Marketing expects **5 times our normal evening peak** on Black Friday.
Will ShopLite hold up? If not, what must change before the 27th?

## 2. The target (agreed with the business)
At **5 × today's peak traffic**:
- every request: **p95 < 1 s**
- checkout (app and web site): **p95 < 800 ms**
- errors: **< 1 %** of requests

Today's peak is about 1.5 checkouts per second, so 5 × means about **7.5 checkouts per second**.

## 3. Production today (from the platform team)
- ShopLite 1.0.0 on Java 25, **10 pods** behind one load balancer.
- Each pod: **CPU limit 500m (half a CPU)**, memory limit 1 GiB.
- Customers use the **mobile app** (JSON API, JWT login) or the **web site** (server pages,
  form login, CSRF-protected forms). Browsing and searching need no account.
- There is no autoscaling: Black Friday runs on the same 10 pods unless we ask for more.

## 4. The data you get (folder `capstone/data`)
Both files are synthetic: made by `scripts/MakeAccessLog.java` for this course. The IP addresses
are documentation ranges, there are no user names, and the session ids are random.

1. `hourly-sessions.csv`: sessions and orders per hour on a normal Friday, 13 November 2026.
2. `access-peak-hour-sample.log`: the load balancer's access log for the evening peak hour,
   18:00-19:00 UTC. It is a **1 % sample by session**: 1 session in 100 that *started* in that hour,
   with **every** request of that session. One line per request:

    203.0.113.127 - - [13/Nov/2026:18:00:22.669 +0000] "GET /api/products?q=shirt HTTP/1.1" 200 4372 "-" "Mozilla/5.0 ..." rt=0.031 sid=bcdd7fb78ffe

   client IP, user (always `-`), time, request, status, bytes, referrer, user agent,
   `rt` = server time in seconds, `sid` = the session's id.

## 5. What you deliver
| # | Deliverable | Lecture |
|---|---|---|
| 1 | A workload model: sessions per second at peak and at 5 ×, journey mix, think time, concurrency, test data, each number traced to the data | 19.2 |
| 2 | A Gatling suite for the four journeys: JWT login and API checkout, form login and CSRF checkout, correlation, unique accounts, open-model populations, the target as assertions, a debug profile | 19.3 |
| 3 | Load, stress and soak runs on one production-sized pod, and the bottleneck you find, proved with the Gatling report and the server's metrics | 19.4 |
| 4 | CI: a pull-request smoke test and a nightly Black Friday test in GitHub Actions, with proof that the gate goes red | 19.5 |
| 5 | A one-page readiness report for me: verdict first | 19.6 |

## 6. How it is marked (20 points)
| Criterion | 4 points | 2 points | 0 points |
|---|---|---|---|
| Workload model | Every rate, share and pause is derived from the data, with the arithmetic and the scaling stated | Numbers are plausible but not traced to the data | "100 users" |
| Script realism | Correlated tokens, cart, order and CSRF; one account per buyer; think time; both checkouts | One of these is missing | Hard-coded ids or a shared account |
| Injection | Open model, one population per journey at its share, a profile per test type | Right total, wrong shape | Closed model or a single scenario |
| Analysis | The report shows where, the server shows why; one change at a time; re-test against the target | A fix without evidence, or evidence without a fix | "It's slow" |
| CI gate | Runs on pull requests and nightly; a red build is shown and explained | Runs but never shown failing | No gate |

## 7. Lab rules (your laptop is not production)
- You test **one pod**, so send **one pod's share**: production traffic ÷ 10.
- Keep every run **≤ 60 s**, **≤ ~10 new sessions per second** and **≤ ~30 users at once**.
  You may shorten the think time to stay inside these limits, if you keep the requests per second
  and say so in your report.
- Reset ShopLite's data before each run: `curl -X POST localhost:8080/api/admin/reset`.
- Never point a load test at a system you don't own.
