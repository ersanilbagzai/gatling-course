package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

public class RestockSimulation extends Simulation {

  static final int SHOPPERS = 12;  // one shopper per second
  static final int UNITS = 3;      // every listed product comes with 3 units
  static final int RESTOCKS = 3;   // the merchant restocks 3 times

  // The shelf: one entry per unit. ONE object, shared by all three scenarios
  static final SharedQueueBuilder SHELF = sharedQueue("shelf");

  // Written by many users at once, so it must be thread-safe
  static final AtomicInteger SOLD = new AtomicInteger();

  // Lists one new product, then puts its 3 units on the shelf
  ChainBuilder listProduct =
      exec(http("Create product")
              .post("/api/products")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"name\":\"Restock Mug\",\"category\":\"Mugs\",\"price\":9.99,\"stock\":3}"))
              .asJson()
              .check(status().is(201), jsonPath("$.id").saveAs("newId")))
          .repeat(UNITS).on(exec(SHELF.put("#{newId}")));

  // Setup step: open the shop with 3 units on the shelf
  ScenarioBuilder seed = scenario("Seed shelf")
      .exec(session -> session.set("username", "user1991"))
      .exec(ApiEndpoints.login)
      .exec(listProduct);

  // Restocks every 4 seconds
  ScenarioBuilder merchant = scenario("Merchant")
      .exec(session -> session.set("username", "user1992"))
      .exec(ApiEndpoints.login)
      .repeat(RESTOCKS).on(pause(4).exec(listProduct));

  // Takes one unit (waits up to 10 seconds for a restock), then buys it
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(counter("shopperNo").startingAt(1))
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

  @Override
  public void after() {
    System.out.println("Units sold: " + SOLD.get());
  }

  {
    setUp(
        seed.injectOpen(atOnceUsers(1))
            // First the seed. When it has finished, the merchant and the shoppers run together
            .andThen(
                merchant.injectOpen(atOnceUsers(1)),
                shopper.injectOpen(rampUsers(SHOPPERS).during(SHOPPERS))))
        .protocols(Protocols.SHOPLITE)
        .slos(
            slo.requests().errorCount().is(0),
            slo.request("Checkout").successCount().is((long) SHOPPERS));
  }
}
