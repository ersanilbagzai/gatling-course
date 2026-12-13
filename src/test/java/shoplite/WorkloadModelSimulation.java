package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import java.util.concurrent.ThreadLocalRandom;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 11.6: the Section 1.5 workload model as three populations. */
public class WorkloadModelSimulation extends Simulation {

  // -Darrivals=2 : new sessions per second, all journeys together (model: 10, demo default: 2)
  static final double ARRIVALS = Double.parseDouble(System.getProperty("arrivals", "2"));

  // -Dduration=30 : seconds of steady arrivals (model: 1200 for a 20-minute test, demo default: 30)
  static final int DURATION = Integer.getInteger("duration", 30);

  // -DthinkMin=1 -DthinkMax=3 : seconds a shopper reads a page (model: 10 to 18, demo default: 1 to 3)
  static final int THINK_MIN = Integer.getInteger("thinkMin", 1);
  static final int THINK_MAX = Integer.getInteger("thinkMax", 3);

  // The scenario mix from Section 1.5: of every 100 arrivals, 60 browse, 25 search, 15 buy
  static final double BROWSE = 0.60;
  static final double SEARCH = 0.25;
  static final double BUY = 0.15;

  // Browse: open three products from the catalog, reading each one
  ChainBuilder openRandomProduct =
      exec(session -> session.set("productId", ThreadLocalRandom.current().nextInt(1, 501)))
          .exec(ApiEndpoints.product);

  ScenarioBuilder browse = scenario("Browse")
      .exec(openRandomProduct).pause(THINK_MIN, THINK_MAX)
      .exec(openRandomProduct).pause(THINK_MIN, THINK_MAX)
      .exec(openRandomProduct);

  // Search: search, read the results, open the first product (the Catalog chain), then read it
  ScenarioBuilder search = scenario("Search")
      .exec(Catalog.browse).pause(THINK_MIN, THINK_MAX);

  // Buy: log in, find a product, add it to the cart, check out
  ScenarioBuilder buy = scenario("Buy")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse).pause(THINK_MIN, THINK_MAX)
      .exec(Cart.addProduct, Checkout.placeOrder);

  {
    // One population per journey, each arriving at its share of the total rate
    setUp(
            browse.injectOpen(constantUsersPerSec(ARRIVALS * BROWSE).during(DURATION)),
            search.injectOpen(constantUsersPerSec(ARRIVALS * SEARCH).during(DURATION)),
            buy.injectOpen(constantUsersPerSec(ARRIVALS * BUY).during(DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
