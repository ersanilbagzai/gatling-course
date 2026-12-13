package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 12.5 (exercise solution): a merchant restocks while shoppers buy. */
public class RestockSimulation extends Simulation {

  // -Dshoppers=12 : shoppers arriving over 12 seconds, one a second (default 12)
  static final int SHOPPERS = Integer.getInteger("shoppers", 12);

  // Every product the merchant lists comes with 3 units
  static final int UNITS = 3;

  // The merchant restocks 3 times, every 4 seconds
  static final int RESTOCKS = 3;

  // The shelf: one entry per unit. ONE object, shared by all three scenarios (lecture 8.4)
  static final SharedQueueBuilder SHELF = sharedQueue("shelf");

  // Plain Java counter, written by many users at once: thread-safe (lecture 12.3)
  static final AtomicInteger SOLD = new AtomicInteger();

  // Before the first user and after the last one: a clean ShopLite (lecture 12.2)
  @Override
  public void before() {
    System.out.println("before(): " + SetupTeardownSimulation.resetShopLite());
  }

  @Override
  public void after() {
    System.out.println("after(): " + SOLD.get() + " units sold, "
        + SetupTeardownSimulation.resetShopLite());
  }

  // Lists one new product and puts its 3 units on the shelf
  ChainBuilder listProduct =
      exec(counter("batch").startingAt(1))
          .exec(http("Create product")
              .post("/api/products")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"name\":\"Restock #{batch}\",\"category\":\"Mugs\","
                  + "\"price\":9.99,\"stock\":" + UNITS + "}")).asJson()
              .check(status().is(201), jsonPath("$.id").saveAs("newId")))
          .repeat(UNITS).on(exec(SHELF.put("#{newId}")));

  // Setup step: open the shop with one product (3 units) on the shelf
  ScenarioBuilder seed = scenario("Seed shelf")
      .exec(session -> session.set("username", "user1991"))
      .exec(ApiEndpoints.login)
      .exec(listProduct);

  // The merchant restocks every 4 seconds
  ScenarioBuilder merchant = scenario("Merchant")
      .exec(session -> session.set("username", "user1992"))
      .exec(ApiEndpoints.login)
      .repeat(RESTOCKS).on(pause(4).exec(listProduct));

  // Shoppers take one unit from the shelf (waiting up to 10 s for a restock), then buy it
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(counter("shopperNo").startingAt(1).upTo(1991))
      .exec(session -> session.set("username", String.format("user%04d", session.getInt("shopperNo"))))
      .exec(ApiEndpoints.login)
      .exitHereIfFailed()
      .exec(SHELF.take("productId").timeout(Duration.ofSeconds(10)))
      .exitHereIfFailed()
      .exec(ApiEndpoints.product, Cart.addProduct, Checkout.placeOrder)
      .exec(session -> {
        SOLD.incrementAndGet();
        return session;
      });

  {
    // Seed first; when it is done, the merchant and the shoppers run together
    setUp(
        seed.injectOpen(atOnceUsers(1))
            .andThen(
                merchant.injectOpen(atOnceUsers(1)),
                shopper.injectOpen(rampUsers(SHOPPERS).during(SHOPPERS))))
        .protocols(Protocols.SHOPLITE)
        .assertions(
            global().failedRequests().count().is(0L),
            details("Checkout").successfulRequests().count().is((long) SHOPPERS));
  }
}
