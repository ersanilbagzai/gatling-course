package shoplite.broken;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;

/** Lecture 14.6, broken run 2: "Green today, but the full-rate run dies with Address already in use." */
public class BrokenRun2Simulation extends Simulation {

  // A partner price-comparison server syncs 6 product prices at once, many times a second
  ScenarioBuilder partnerSync = scenario("Partner sync")
      .exec(http("Sync product 1").get("/api/products/1")
          .resources(
              http("Sync product 2").get("/api/products/2"),
              http("Sync product 3").get("/api/products/3"),
              http("Sync product 4").get("/api/products/4"),
              http("Sync product 5").get("/api/products/5"),
              http("Sync product 6").get("/api/products/6")));

  {
    setUp(partnerSync.injectOpen(constantUsersPerSec(10).during(30))).protocols(Protocols.SHOPLITE.shareConnections());
  }
}
