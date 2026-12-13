package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class GroupsSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Browse and buy")
      .exec(session -> session.set("username", "user0001"))
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .group("Browse").on(
          exec(http("Search shoes").get("/api/products").queryParam("q", "shoe")),
          pause(2),
          exec(http("Product 1").get("/api/products/1")))
      .group("Buy").on(
          exec(http("Add to cart").post("/api/cart/items")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"productId\":1,\"quantity\":1}")).asJson()
              .check(jsonPath("$.cartId").saveAs("cartId"))),
          exec(http("Checkout").post("/api/checkout")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
              .check(status().is(201))));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
