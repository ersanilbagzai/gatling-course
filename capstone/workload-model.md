# Workload model: ShopLite, Black Friday 2026 (instructor solution)

Source: `java scripts/LogStats.java capstone/data 100` on the brief's data.

## 1. Production, normal evening peak (18:00-19:00)
| Number | Value | How |
|---|---|---|
| Sessions in the day | 240,000 | sum of `hourly-sessions.csv` |
| Peak hour | 36,000 sessions, 5,400 orders | the 18:00 row |
| Peak-to-average | 3.6 | 36,000 / (240,000 / 24) |
| Arrival rate λ | **10 sessions/s** | 360 sampled sessions × 100 / 3,600 s |
| Journey mix | Browse 60 %, Search 25 %, App buy 10 %, Web buy 5 % | 216, 90, 36, 18 of 360 sessions |
| Checkouts | 1.5/s | (10 % + 5 %) × 10/s; matches 5,400 orders / 3,600 s |
| Requests per session | 7, 8, 12, 12; **8.0** on average | lines per session, per journey |
| Requests per second | **80** | 10 × 8.0 |
| Think time | mean **15.3 s** (median 12.5, p90 28.6) | gaps between pages; the 54 redirect follow-ups (0.03 s) left out |
| Session length W | **≈ 121 s** | 105 s first-to-last request + 15.3 s reading the last page + ~0.3 s of server time |
| Users at once L | **≈ 1,210** | Little's law: L = λ × W = 10 × 121 |

## 2. Black Friday (5 ×)
| Number | Whole shop | One pod (÷ 10) |
|---|---|---|
| Sessions per second | 50 | **5.0** (Browse 3.0, Search 1.25, App buy 0.5, Web buy 0.25) |
| Requests per second | 400 | **40** |
| Checkouts per second | 7.5 | 0.75 |
| Users at once (real think time) | ≈ 6,050 | ≈ 605 |

## 3. The lab (one pod, one laptop)
| Choice | Value | Why |
|---|---|---|
| Traffic | one pod's share: 1.0 session/s × multiplier | the lab has 1 pod, production has 10 |
| Think time | uniform 0.25-0.75 s (mean 0.5 s = 15.3 s / 30) | keeps users at once ≤ ~30; requests per second per pod unchanged |
| Session length | ≈ 4 s (121 s / 30) | so L = 5 × 4 ≈ 20 users at 5 × |
| Load test | ramp to 5 × in 10 s, hold 40 s | ≤ 60 s rule |
| Stress test | 5 ×, 5.5 ×, 6 ×, 12 s each | where does it bend? (verified: 27 users at once at 6 ×, just under the ceiling) |
| Ceiling | the run stops if a 28th shopper would be inside at once | the lab's ≤ 30 rule holds even when ShopLite slows down and an open model keeps sending |
| Soak | 5 × for 55 s | a method demo: a real soak runs for hours |
| Accounts | app buyers user0001-1000, web buyers user1001-2000, one each, used once | 5 × for 50 s needs about 23 + 12 accounts |

## 4. What the lab cannot tell us
- Real think time changes how many users are idle at once (memory per session), not requests per second.
- The lab pod keeps its database (H2) inside the pod; production uses Postgres on its own machine.
- One laptop also runs the load generator: check its CPU in every run.
