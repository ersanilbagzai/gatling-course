package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Catalog;
import shoplite.config.Settings;

/** Lecture 11.1: open injection. Each step says when users ARRIVE. Each user browses once: 2 requests. */
public class OpenInjectionSimulation extends Simulation {

  // One visit: Search products, read for 1 to 2 s, Product details. 2 requests per user
  ScenarioBuilder browse = scenario("Browse catalog").exec(Catalog.browse);

  {
    // 0 + 5 + 10 + 50 + 150 = 215 users, x 2 requests = 430 requests, in about 37 s
    setUp(
        browse.injectOpen(
            nothingFor(2),                                         // 0 users for 2 s
            atOnceUsers(5),                                        // 5 users at once
            rampUsers(10).during(5),                               // 10 users in total, spread over 5 s
            constantUsersPerSec(Settings.ARRIVAL_RATE).during(10), // 5 users/s x 10 s = 50 users
            // (5 + 10) / 2 x 20 s = 150 users: the area under the ramp
            rampUsersPerSec(Settings.ARRIVAL_RATE).to(Settings.PEAK_RATE).during(Settings.RAMP_SECONDS)))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
