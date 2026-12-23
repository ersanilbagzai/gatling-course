package shoplite.suite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.Simulation;
import shoplite.Protocols;

/** The checkout journey on its own, 1 user a second for 10 seconds. */
public class CheckoutSmokeSimulation extends Simulation {
  {
    setUp(Journeys.CHECKOUT.injectOpen(constantUsersPerSec(1).during(10)))
        .protocols(Protocols.SHOPLITE)
        .slos(slo.requests().errorCount().is(0));
  }
}
