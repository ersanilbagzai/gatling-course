package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class OptionalChecksSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Optional and conditional checks")
      .exec(session -> session.set("username", "user0001"))
      // 1. A search that finds nothing: 200 with "content": []
      .exec(http("Search nothing").get("/api/products").queryParam("q", "zzzz")
          .check(jsonPath("$.content[0].id").saveAs("productId")))
      // 2. Two answers are both fine: 200 or 404
      .exec(http("Product 1").get("/api/products/1"))
      .exec(http("Product 600").get("/api/products/600"))
      // 3. Several saved values, checked together
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Add to cart").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":5,\"quantity\":2}")).asJson()
          .check(jsonPath("$.cartId").saveAs("cartId"), jsonPath("$.total").saveAs("cartTotal")))
      .exec(http("Checkout").post("/api/checkout")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
          .check(status().is(201), jsonPath("$.total").saveAs("orderTotal")));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
