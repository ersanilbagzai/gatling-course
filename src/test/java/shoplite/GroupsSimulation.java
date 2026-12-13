package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class GroupsSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Browse and buy")
      .exec(session -> session.set("username", "user0001"))
      .exec(http("request_0").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("request_1").get("/api/products").queryParam("q", "shoe"))
      .pause(2)
      .exec(http("request_2").get("/api/products/1"))
      .exec(http("request_3").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":1,\"quantity\":1}")).asJson()
          .check(jsonPath("$.cartId").saveAs("cartId")))
      .exec(http("request_4").post("/api/checkout")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
          .check(status().is(201)));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
