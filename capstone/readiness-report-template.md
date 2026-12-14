# Black Friday readiness: <system>, <date>

**Verdict:** <READY / READY WITH RISKS / NOT READY> for <target load>. <One sentence why.>

## 1. Objective
<The business question, word for word from the brief, and the target you checked.>

## 2. Workload and environment
- Model: <sessions/s at peak, journey mix, think time, where each number comes from>
- Tested: <profile, multiplier, duration, per-journey rates, scale factors and why>
- System: <version, pod size, instances, database, differences from production>
- Not tested: <loads, durations, components left out>

## 3. Results vs target
| Target | Limit | Before fix | After fix |
|---|---|---|---|
| Every request p95 | < 1,000 ms | <worst request: ms> | <ms> |
| Checkout p95 (app / web) | < 800 ms | <ms / ms> | <ms / ms> |
| Errors | < 1% | <%> | <%> |

## 4. Bottleneck found
| Symptom (Gatling) | Evidence (server) | Cause | Fix | Re-test |
|---|---|---|---|---|

## 5. Stress and soak
- Stress: <highest multiplier that met the target; what failed first>
- Soak: <drift in p95, heap, errors over the run; how long it ran>

## 6. Risk
- <What could still go wrong, how likely, how bad, owner>

## 7. Recommendation
1. <Action, owner, date, success criterion>

Appendix: reports <folders>, run descriptions <...>, Gatling <version>, `shoplite.capstone.BlackFridaySimulation` at <git tag>, CI: <workflow names>.
