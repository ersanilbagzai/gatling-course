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
1. **A one-page workload model:** sessions per second at peak and at 5 ×, journey mix, think time and the
   Little's Law check, each number traced to the data.
2. **A Gatling suite** in the course's framework shape: JWT login, CSRF checkout, correlation, one account
   per buyer, and open-model populations for browsers, searchers and buyers.
3. **SLOs that encode the target**, and a one-user debug run.
4. **A bottleneck analysis:** the symptom in the report, the evidence on the server, the fix and a re-run.
5. **A GitHub Actions workflow:** a smoke run per pull request and a nightly load run, with proof that the
   gate goes red.
6. **A one-page readiness report** for me: verdict first.

## 6. How it is marked (100 points)
| Criterion | Points | You pass when |
|---|---|---|
| Workload model | 20 | Rates, mix and think time come from the logs, and the user count is justified |
| Script realism | 25 | Correlation, unique data and think time; no hard-coded ids; named requests and groups |
| Correct injection | 15 | Open model; the users charts match the model at 1 × and 5 × |
| Analysis quality | 25 | The bottleneck is named with evidence from the report and the server, and a re-run proves the fix |
| CI gate | 15 | The pipeline fails on a missed SLO, shown once on purpose |

## 7. Lab rules (your laptop is not production)
- You test **one pod**, so send **one pod's share**: production traffic ÷ 10.
- Keep every run **≤ 60 s**, **≤ ~10 new sessions per second** and **≤ ~30 users at once**.
  You may shorten the think time to stay inside these limits, if you keep the requests per second
  and say so in your report.
- Reset ShopLite's data before each run: `curl -X POST localhost:8080/api/admin/reset`.
- Never point a load test at a system you don't own.
