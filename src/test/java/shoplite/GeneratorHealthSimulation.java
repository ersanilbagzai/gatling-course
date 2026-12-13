package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Catalog;

/** Lecture 14.3: a steady, small load to watch the load generator itself while it runs. */
public class GeneratorHealthSimulation extends Simulation {

  // -Drate=10 : shoppers arriving per second (default 10, the course's local limit)
  static final double RATE = Double.parseDouble(System.getProperty("rate", "10"));

  // -Dduration=30 : seconds of arrivals (default 30)
  static final int DURATION = Integer.getInteger("duration", 30);

  // One visit: Search products, read for 1 to 2 s, Product details. 2 requests per user
  ScenarioBuilder browse = scenario("Browse catalog").exec(Catalog.browse);

  {
    setUp(browse.injectOpen(constantUsersPerSec(RATE).during(DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
