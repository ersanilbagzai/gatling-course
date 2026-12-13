package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class DebugSimulation extends Simulation {

  // -Dusers=N sets the user count (default 1). Lecture 3.4
  int users = Integer.getInteger("users", 1);

  HttpProtocolBuilder httpProtocol = http
      .baseUrl("http://localhost:8080")
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  ScenarioBuilder shop = scenario("Debug cart")
      .exec(http("Login")
          .post("/api/auth/login")
          .body(StringBody("{\"username\":\"user0001\",\"password\":\"shoplite\"}"))
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(session -> {
        System.out.println(session);
        System.out.println("token = " + session.getString("token"));
        return session;
      })
      .exec(http("Add to cart")
          .post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":1,\"quantity\":1}")))
      .exec(http("Product 1")
          .get("/api/products/1")
          .check(jsonPath("$.name").is("Steel Shirt 1")));

  {
    setUp(shop.injectOpen(atOnceUsers(users))).protocols(httpProtocol);
  }
}
