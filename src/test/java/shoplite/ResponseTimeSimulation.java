package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

/** Lecture 14.5: the same request twice per user: on a new connection, then on a kept-alive one. */
public class ResponseTimeSimulation extends Simulation {

  ScenarioBuilder shopper = scenario("Shopper")
      // A new user has no connection yet: this response time includes the TCP connect
      .exec(http("Product - new connection").get("/api/products/1"))
      // Same request, same user: the connection is reused, no connect this time
      .exec(http("Product - reused connection").get("/api/products/1"));

  {
    setUp(shopper.injectOpen(constantUsersPerSec(5).during(20))).protocols(Protocols.SHOPLITE);
  }
}
