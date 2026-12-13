package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Catalog;
import shoplite.config.Settings;

/** Lecture 11.3: stairs for a capacity test, a stress peak for a spike. Pick one with -Dshape. */
public class CapacitySimulation extends Simulation {

  ScenarioBuilder browse = scenario("Browse catalog")
      .exec(Catalog.browse)
      // Breakpoint guard: the first failed visit stops the whole run, gently, and we still get a report
      .stopLoadGeneratorIf("Breakpoint: a visit failed", session -> session.isFailed());

  // Stairs: 2, 4, 6, 8 users/s, 8 s per level, 2 s ramps in between = 190 users in 38 s
  OpenInjectionStep stairs =
      incrementUsersPerSec(Settings.STEP_RATE)
          .times(Settings.LEVELS)
          .eachLevelLasting(Settings.LEVEL_SECONDS)
          .separatedByRampsLasting(2)
          .startingFrom(Settings.STEP_RATE);

  // Spike: 100 users in 20 s, bunched in the middle
  OpenInjectionStep spike = stressPeakUsers(Settings.PEAK_USERS).during(20);

  {
    setUp(browse.injectOpen(Settings.SHAPE.equals("spike") ? spike : stairs))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
