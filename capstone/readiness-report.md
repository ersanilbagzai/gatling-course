# Black Friday readiness: ShopLite 1.0.0, 20 November 2026

**Verdict:** NOT READY on today's pods (500m CPU): at 5 × traffic, logins take 1.7-2 s and shoppers pile up.
READY WITH RISKS with 1 CPU per pod: every target met with wide margin, up to 6 × traffic; long-run
behaviour (one 0.85 s pause) is not yet proven.

## 1. Objective
"Marketing expects 5 times our normal evening peak on Black Friday. Will ShopLite hold up? If not,
what must change before the 27th?" Target at 5 × (about 7.5 checkouts/s):
every request p95 < 1 s, checkout (app and web site) p95 < 800 ms, errors < 1 %.

## 2. Workload and environment
- Model: from the 18:00 peak hour of a normal Friday (`capstone/data`): 10 sessions/s, 60 % browse,
  25 % search, 10 % app buyers, 5 % web buyers; 8 requests per session (80/s); 15.3 s between pages.
  Black Friday = 50 sessions/s, 400 requests/s, 7.5 checkouts/s for the whole shop.
- Tested: ONE pod with one pod's share (÷ 10): 5 sessions/s, 40 requests/s, 0.75 checkouts/s,
  ramp 10 s then 40 s at full load. Readers pause 0.5 s instead of 15.3 s (÷ 30) so a laptop can
  run it: requests per second per pod are unchanged, idle sessions are fewer. Every buyer uses
  their own account. Each pod was warmed up with a 20 s run first.
- System: ShopLite 1.0.0, Java 25, the production jar in a container with the pod's limits
  (0.5 CPU or 1 CPU, 1 GiB), built-in H2 database, no other changes.
- Not tested: 10 pods behind the load balancer, the production database (Postgres), real
  think time (memory for 6,000 idle web sessions), runs longer than 1 minute, cold pods
  starting during the peak.

## 3. Results vs target
| Target | Limit | 500m pod (today) | 1 CPU pod |
|---|---|---|---|
| Every request p95 | < 1,000 ms | **2,007 ms** (Form login; API login 1,977 ms) | 214 ms (Form login) |
| Checkout p95 (app / web) | < 800 ms | 304 / 400 ms (only a few orders got through) | 13 / 9 ms |
| Errors | < 1 % | 0 % | 0 % |
| Repeated runs | | failed 6 of 7 (logins 0.87-2.1 s); 3 stopped early at 28-29 shoppers at once | passed 6 of 6 (logins 118-362 ms, 22-24 at once) |

## 4. Bottleneck found
| Symptom (Gatling) | Evidence (server) | Cause | Fix | Re-test |
|---|---|---|---|---|
| Logins p95 1.7-2 s, then every request slows (product list up to 0.6 s) and shoppers pile up: the test stops at 28 at once | CPU at 100 % of the pod's limit during the load; CPU throttled in 55-60 % of periods; server-side login time = Gatling's; DB pool not waiting; GC 0.02 s; load generator at a few % CPU | The 500m CPU limit. Every login checks a BCrypt password hash, a burst of CPU; half a CPU stretches each burst and queues the next | Pod CPU limit 1 CPU (only change) | Same test: logins 183 ms, checkout 13/9 ms, CPU 30 % of the limit, PASS |

## 5. Stress and soak (1 CPU pod)
- Stress: 5 ×, 5.5 ×, 6 ×: every target still met at 6 × (login p95 194 ms). No breaking point up to 6 × (the lab stops at 27 shoppers at once, so higher was not tested).
- Soak: 5 × for 55 s only (a method check, not a real soak): p95, heap and threads flat,
  but one 0.85 s full garbage collection (cause: code cache full) set the slowest response (847 ms).

## 6. Risk
- Long pauses: the JVM picks its simplest garbage collector on a 1 CPU pod; one 0.85 s pause in
  55 s. Likely in a long run, medium impact (p95 met, p99 hurt). Owner: platform team.
- Untested parts: Postgres and 10 pods together may add a new limit. Medium likelihood. Owner: QA.
- Login storms: if the app logs everyone in again (e.g. after a release), the login rate rises
  above the model. Owner: mobile team.

## 7. Recommendation
1. Set the ShopLite CPU limit to 1 CPU on all 10 pods by 23 November; success = the nightly
   Black Friday test (`Capstone nightly`) green every night until Black Friday. Owner: platform team.
2. Run a 4-hour soak at 5 × on a 1 CPU pod with GC logs; if full pauses repeat, test
   `-XX:ActiveProcessorCount=2`. Owner: QA, by 25 November.
3. Later: cut login cost (keep sessions alive with refresh tokens instead of new logins). Owner: mobile team.

Appendix: (course lab: the runs were recorded on 14 December 2026) Gatling 3.16.1, `shoplite.capstone.BlackFridaySimulation` at tag `v3-20-04-end`, runs k050d
(500m) and k100d (1 CPU) with the nightly job's load step, k100-stress, p10-soak; pod: `capstone/staging.compose.yaml`;
CI: `.github/workflows/capstone-nightly.yml`, `perf-gate.yml` job `capstone-smoke`.
