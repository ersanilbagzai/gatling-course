package shoplite.suite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.Simulation;
import shoplite.Protocols;

/** Lecture 12.4: both journeys in ONE simulation, so they share one run and one report. */
public class ShopSuiteSimulation extends Simulation {
  {
    setUp(
        Journeys.CATALOG.injectOpen(constantUsersPerSec(1).during(10)),
        Journeys.CHECKOUT.injectOpen(constantUsersPerSec(1).during(10)))
        .protocols(Protocols.SHOPLITE)
        .slos(slo.requests().errorCount().is(0));
  }
}
