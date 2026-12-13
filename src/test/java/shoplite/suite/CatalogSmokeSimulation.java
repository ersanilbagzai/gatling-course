package shoplite.suite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.Simulation;
import shoplite.Protocols;

/** Lecture 12.4: the catalog on its own, 1 user a second for 10 seconds. */
public class CatalogSmokeSimulation extends Simulation {
  {
    setUp(Journeys.CATALOG.injectOpen(constantUsersPerSec(1).during(10)))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
