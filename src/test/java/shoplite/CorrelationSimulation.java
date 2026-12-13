package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelationSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Web shop checkout")
      .exec(session -> session.set("username", "user0001"))
      // 1. Log in with the form (lecture 4.5)
      .exec(http("Login page").get("/shop/login")
          .check(css("input[name=_csrf]", "value").saveAs("csrf")))
      .exec(http("Form login").post("/shop/login")
          .formParam("username", "#{username}")
          .formParam("password", "shoplite")
          .formParam("_csrf", "#{csrf}")
          .check(css("h1").is("Products")))
      // 2.-5. Recorded journey: these values were copied from one browser session
      .exec(http("Search shoes").get("/shop/products").queryParam("q", "shoe"))
      .exec(http("Add to cart").post("/shop/cart/add")
          .formParam("productId", "5")
          .formParam("_csrf", "#{csrf}"))
      .exec(http("Checkout page").get("/shop/checkout"))
      .exec(http("Place order").post("/shop/checkout")
          .formParam("cartId", "840cbcb7-bbd5-4b79-aed2-9ea097530d66")
          .formParam("fullName", "Test Shopper")
          .formParam("address", "1 Test Street")
          .formParam("_csrf", "#{csrf}"))
      // 6. Prove it through the API: same order, same total
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Get order").get("/api/orders/ebeaa87c-9a1e-4299-a497-870f11f86d66")
          .header("Authorization", "Bearer #{token}"));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
