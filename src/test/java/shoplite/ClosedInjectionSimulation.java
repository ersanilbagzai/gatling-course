package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Catalog;
import shoplite.config.Settings;

/** Lecture 11.2: closed injection. Each step says how many users are INSIDE. One leaves, one enters. */
public class ClosedInjectionSimulation extends Simulation {

  // Same visit as 11.1: 2 requests, about 1.5 s from arrival to exit
  ScenarioBuilder browse = scenario("Browse catalog").exec(Catalog.browse);

  {
    setUp(
        browse.injectClosed(
            rampConcurrentUsers(0).to(Settings.CONCURRENT).during(10),                 // 0 -> 10 inside, over 10 s
            constantConcurrentUsers(Settings.CONCURRENT).during(Settings.HOLD_SECONDS))) // 10 inside, for 20 s
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
