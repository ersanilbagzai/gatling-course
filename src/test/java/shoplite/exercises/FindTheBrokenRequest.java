package shoplite.exercises;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class FindTheBrokenRequest extends Simulation {

  HttpProtocolBuilder httpProtocol = http
      .baseUrl("http://localhost:8080")
      .acceptHeader("application/json");

  ScenarioBuilder shopper = scenario("Shopper")
      .exec(http("Search shirts").get("/api/products?q=shirt"))
      .exec(http("Product 2").get("/api/products/2"))
      .exec(http("Login")
          .post("/api/auth/login")
          .header("Content-Type", "application/json")
          .body(StringBody("{\"username\":\"user0001\",\"password\":\"shoplite\"}")));

  {
    setUp(shopper.injectOpen(atOnceUsers(1))).protocols(httpProtocol);
  }
}
