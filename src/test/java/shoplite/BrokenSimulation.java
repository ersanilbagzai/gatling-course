package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

// Exercise 3.5: something in this simulation is broken. Find it using the logs only.
public class BrokenSimulation extends Simulation {

  int users = Integer.getInteger("users", 1);

  HttpProtocolBuilder httpProtocol = http
      .baseUrl("http://localhost:8080")
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  ScenarioBuilder shopper = scenario("Shopper")
      .exec(http("Login")
          .post("/api/auth/login")
          .body(StringBody("{\"username\":\"user0001\",\"password\":\"shoplite\"}"))
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Add to cart")
          .post("/api/cart/items")
          .header("Authorization", "#{token}")
          .body(StringBody("{\"productID\":1,\"quantity\":1}")))
      .exec(http("Product 1")
          .get("/api/products/1"));

  {
    setUp(shopper.injectOpen(atOnceUsers(users))).protocols(httpProtocol);
  }
}
