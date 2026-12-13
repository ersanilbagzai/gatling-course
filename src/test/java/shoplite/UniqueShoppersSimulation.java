package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Checkout;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

/**
 * Exercise 8.7: 1,000 unique shoppers.
 *
 * Today every shopper logs in as user0001 and buys product 1, so they all share one cart.
 *
 * TODO 1 (generate): build Settings.SHOPPERS records, one per shopper:
 *   username user0001, user0002 ... and a productId from 1 to 500. Each record is used once.
 * TODO 2 (feed): give each shopper its own record, in place of the shared one.
 * TODO 3 (prove it): after adding to cart, GET /api/cart must hold exactly 1 item.
 *
 * Run: ./mvnw gatling:test -Dgatling.simulationClass=shoplite.UniqueShoppersSimulation
 * Target: -Dshoppers=1000 (default 10)
 */
public class UniqueShoppersSimulation extends Simulation {

  ScenarioBuilder shoppers = scenario("Unique shoppers")
      // TODO 1 and 2: replace this shared record with a feeder
      .exec(session -> session.set("username", "user0001").set("productId", 1))
      .exec(ApiEndpoints.login)
      .exitHereIfFailed()
      // TODO 3: check the cart between these two steps
      .exec(ApiEndpoints.addToCart, Checkout.placeOrder);

  {
    // About 10 shoppers per second: 10 shoppers take 1 s, 1,000 take 100 s
    setUp(shoppers.injectOpen(rampUsers(Settings.SHOPPERS).during(Math.max(1, Settings.SHOPPERS / 10))))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
