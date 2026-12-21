package shoplite.exercises;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

/**
 * Exercise 6.2: this simulation has two mistakes. Find them from the logs only, not from this file.
 *
 * ./mvnw gatling:test -Dgatling.simulationClass=shoplite.exercises.FindTheBrokenRequest -DhttpLog=DEBUG
 */
public class FindTheBrokenRequest extends Simulation {

  HttpProtocolBuilder httpProtocol = http
      .baseUrl(System.getProperty("baseUrl", "http://localhost:8080"))
      .acceptHeader("application/json");

  ScenarioBuilder shopper = scenario("Shopper")
      .exec(http("Search shirts").get("/api/products").queryParam("q", "shirt"))
      .exec(http("Product 2").get("/api/products/2/details"))
      .exec(http("Login")
          .post("/api/auth/login")
          .header("Content-Type", "text/plain")
          .body(StringBody("{\"username\":\"user0001\",\"password\":\"shoplite\"}")));

  {
    setUp(shopper.injectOpen(atOnceUsers(1))).protocols(httpProtocol);
  }
}
