package shoplite.migration;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;

/**
 * Lecture 18.2: CheckoutFromJmeterSimulation after the manual rework. Same journey, but
 * arrivals instead of looping threads, failing checks instead of silent defaults, pass marks in code.
 */
public class CheckoutMigratedSimulation extends Simulation {

  // Rework 1: one account per virtual user (user0001, user0002, ...), like lecture 8.7, not 10 recycled rows
  ChainBuilder login = exec(session -> session.set("username", String.format("user%04d", session.userId())))
      .exec(
          http("API login")
              .post("/api/auth/login")
              .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
              // Rework 2: no withDefault("NOT_FOUND"). A missing token fails the request, here, not 3 requests later
              .check(jsonPath("$.accessToken").saveAs("token")))
      .exitHereIfFailed();

  ChainBuilder browse = exec(
          http("Search products")
              .get("/api/products").queryParam("q", "shoe")
              .check(jsonPath("$.content[0].id").saveAs("productId")))
      .pause(1, 2)
      .exec(http("Product details").get("/api/products/#{productId}"));

  ChainBuilder buy = group("Buy").on(
      exec(
          http("Add to cart")
              .post("/api/cart/items")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"productId\":#{productId},\"quantity\":1}")).asJson()
              .check(jsonPath("$.cartId").saveAs("cartId")))
      .pause(1)
      .exec(
          http("Checkout")
              .post("/api/checkout")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
              .check(status().is(201), jsonPath("$.orderId").saveAs("orderId")))
      .exec(
          http("Get order")
              .get("/api/orders/#{orderId}")
              .header("Authorization", "Bearer #{token}")
              .check(jsonPath("$.status").is("PLACED"))));

  // Rework 3: no repeat(4). One virtual user = one shopper's visit
  ScenarioBuilder shoppers = scenario("Shoppers").exec(login, browse, buy);

  {
    // Rework 4: an open model. 1 shopper arrives per second for 20 s = 20 checkouts, whatever ShopLite's speed
    setUp(shoppers.injectOpen(constantUsersPerSec(1).during(20)))
        // Rework 5: the course's shared protocol (-DbaseUrl, SHOPLITE_URL, default localhost:8080)
        .protocols(Protocols.SHOPLITE)
        // Rework 6: JMeter's listeners become the HTML report; the pass marks become assertions
        .assertions(
            details("Buy", "Checkout").responseTime().percentile(95.0).lt(800),
            global().failedRequests().percent().lt(1.0));
  }
}
