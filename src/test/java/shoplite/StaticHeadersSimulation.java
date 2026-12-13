package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.config.Settings;

public class StaticHeadersSimulation extends Simulation {

  // The shared protocol, plus two headers on EVERY request. Both values are read once, from config
  HttpProtocolBuilder protocol = Protocols.SHOPLITE
      .header("X-Test-Run", Settings.TEST_RUN)
      .authorizationHeader("Bearer " + Settings.API_TOKEN);

  ScenarioBuilder scn = scenario("Static headers")
      .exec(http("My cart").get("/api/cart").check(jsonPath("$.cartId").exists()))
      .exec(http("Product 1").get("/api/products/1"));

  {
    // Fail fast at build time: without a token every request would be a 401
    if (Settings.API_TOKEN.isEmpty()) {
      throw new IllegalStateException("SHOPLITE_TOKEN is not set (lecture 9.1)");
    }
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(protocol);
  }
}
