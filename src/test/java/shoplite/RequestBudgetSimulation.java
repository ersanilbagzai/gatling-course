package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import java.time.Duration;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 11.5: stop after a number of requests, not after a time. */
public class RequestBudgetSimulation extends Simulation {

  // -Drepeats=25 : searches per virtual user (default 25). -Dusers sets the users (default 1)
  static final int REPEATS = Integer.getInteger("repeats", 25);

  // -DmaxSeconds=60 : the safety net. The run stops here, even if users are still busy
  static final int MAX_SECONDS = Integer.getInteger("maxSeconds", 60);

  // The request budget: users x repeats x 1 request each time
  static final long BUDGET = (long) Settings.USERS * REPEATS;

  // Each user searches REPEATS times, 200 ms apart, then leaves
  ScenarioBuilder searcher = scenario("Search budget")
      .repeat(REPEATS).on(
          exec(ApiEndpoints.search).pause(Duration.ofMillis(200)));

  {
    setUp(searcher.injectOpen(atOnceUsers(Settings.USERS)))
        .protocols(Protocols.SHOPLITE)
        .maxDuration(Duration.ofSeconds(MAX_SECONDS))
        // Exactly the budget, or the build fails (a cut-short run must not pass)
        .assertions(global().allRequests().count().is(BUDGET));
  }
}
