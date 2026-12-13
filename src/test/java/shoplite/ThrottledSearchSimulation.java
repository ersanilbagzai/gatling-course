package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 11.4: a throttle caps requests per second. It never adds users, so inject enough of them. */
public class ThrottledSearchSimulation extends Simulation {

  // One request per loop, as the docs advise. Users loop forever: the end of the throttle stops the run
  ScenarioBuilder searches = scenario("Throttled search")
      .forever().on(exec(ApiEndpoints.search));

  {
    // 5 workers that never stop. Unthrottled, they could send hundreds of searches a second
    setUp(searches.injectOpen(atOnceUsers(Settings.WORKERS)))
        .protocols(Protocols.SHOPLITE)
        // 0 -> 10 rps in 10 s, hold 20 s, drop to 5 rps, hold 10 s, then stop: 40 s in all
        .throttle(
            reachRps(Settings.MAX_RPS).in(10),
            holdFor(Settings.HOLD_SECONDS),
            jumpToRps(Settings.MAX_RPS / 2),
            holdFor(10))
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
