package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ThreeEndpointsSimulation extends Simulation {

  // 1. Protocol: where requests go and the headers they share
  HttpProtocolBuilder httpProtocol = http
      .baseUrl("http://localhost:8080")
      .acceptHeader("application/json");

  // 2. Scenario: what one virtual user does
  ScenarioBuilder browse = scenario("Browse three endpoints")
      .exec(http("Health").get("/actuator/health"))
      .exec(http("Search shoes").get("/api/products?q=shoe"))
      .exec(http("Product 1").get("/api/products/1"));

  // 3. Injection + setUp: how many users, and how they arrive
  {
    setUp(browse.injectOpen(atOnceUsers(1))).protocols(httpProtocol);
  }
}
