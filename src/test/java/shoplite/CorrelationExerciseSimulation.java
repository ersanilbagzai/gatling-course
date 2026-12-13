package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelationExerciseSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Correlation exercise")
      .exec(session -> session.set("username", "user0002"))
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      // 1. Search: save the SECOND product's id and name
      .exec(http("Search shoes").get("/api/products").queryParam("q", "shoe")
          .check(
              jsonPath("$.content[1].id").saveAs("productId"),
              jsonPath("$.content[1].name").saveAs("productName")))
      // 2. Add 2 of it: the cart line is nested in the items array
      .exec(http("Add to cart").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":#{productId},\"quantity\":2}")).asJson()
          .check(
              jsonPath("$.items[0].productName").isEL("#{productName}"),
              jsonPath("$.items[0].quantity").ofInt().is(2),
              jsonPath("$.cartId").saveAs("cartId")))
      // 3. Checkout: a create answers 201
      .exec(http("Checkout").post("/api/checkout")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
          .check(status().is(201), jsonPath("$.orderId").saveAs("orderId")))
      // 4. Read the order back
      .exec(http("Get order").get("/api/orders/#{orderId}")
          .header("Authorization", "Bearer #{token}")
          .check(
              header("Content-Type").is("application/json"),
              jsonPath("$.itemCount").ofInt().is(2),
              jsonPath("$.status").in("PLACED", "PAID", "SHIPPED")));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
