package shoplite.migration;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

/** Lecture 18.5: the course's checkout journey at the same load as migration/k6/checkout.js. */
public class CheckoutK6TwinSimulation extends Simulation {

  // The chains from Section 6: login (user0001, user0002, ...), search + product, add to cart, checkout + get order
  ScenarioBuilder shoppers = scenario("Shoppers")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse)
      .group("Buy").on(Cart.addProduct, Checkout.placeOrder);

  {
    // 1 new shopper per second for 30 s, like k6's constant-arrival-rate with rate 1
    setUp(shoppers.injectOpen(constantUsersPerSec(1).during(30)))
        .protocols(Protocols.SHOPLITE)
        // The same pass marks as the k6 thresholds
        .assertions(
            details("Buy", "Checkout").responseTime().percentile(95.0).lt(800),
            global().failedRequests().percent().lt(1.0));
  }
}
