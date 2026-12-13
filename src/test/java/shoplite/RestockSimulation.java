package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 12.5 (exercise starter): a merchant restocks while shoppers buy. Not wired up yet. */
public class RestockSimulation extends Simulation {

  // -Dshoppers=12 : shoppers arriving over 12 seconds, one a second (default 12)
  static final int SHOPPERS = Integer.getInteger("shoppers", 12);

  // Every product the merchant lists comes with 3 units
  static final int UNITS = 3;

  // The merchant restocks 3 times, every 4 seconds
  static final int RESTOCKS = 3;

  // Lists one new product. Batch numbers 1, 2, 3 ... are shared by everybody who runs this chain
  ChainBuilder listProduct =
      exec(counter("batch").startingAt(1))
          .exec(http("Create product")
              .post("/api/products")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"name\":\"Restock #{batch}\",\"category\":\"Mugs\","
                  + "\"price\":9.99,\"stock\":" + UNITS + "}")).asJson()
              .check(status().is(201), jsonPath("$.id").saveAs("newId")));

  // Setup step: open the shop with one product on the shelf
  ScenarioBuilder seed = scenario("Seed shelf")
      .exec(session -> session.set("username", "user1991"))
      .exec(ApiEndpoints.login)
      .exec(listProduct);

  // The merchant restocks every 4 seconds
  ScenarioBuilder merchant = scenario("Merchant")
      .exec(session -> session.set("username", "user1992"))
      .exec(ApiEndpoints.login)
      .repeat(RESTOCKS).on(pause(4).exec(listProduct));

  // Shoppers use accounts user0001, user0002 ...
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(counter("shopperNo").startingAt(1).upTo(1991))
      .exec(session -> session.set("username", String.format("user%04d", session.getInt("shopperNo"))))
      .exec(ApiEndpoints.login)
      .exitHereIfFailed()
      // TODO: take one unit from the shelf instead of always buying product 1
      .exec(session -> session.set("productId", 1))
      .exec(ApiEndpoints.product, Cart.addProduct, Checkout.placeOrder);

  {
    // TODO: seed first, then the merchant and the shoppers together
    setUp(
        seed.injectOpen(atOnceUsers(1)),
        merchant.injectOpen(atOnceUsers(1)),
        shopper.injectOpen(rampUsers(SHOPPERS).during(SHOPPERS)))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
