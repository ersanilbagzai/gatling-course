package shoplite.analysis;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.Protocols;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 15.5: one steady load that touches the shoe page, the product page and checkout. */
public class BottleneckHuntSimulation extends Simulation {

  // -Darrivals=4.5 : new shoppers per second, both journeys together (default 4.5 = 1.5 buyers per second)
  static final double ARRIVALS = Double.parseDouble(System.getProperty("arrivals", "4.5"));

  // -Dduration=30 : seconds of steady arrivals (default 30)
  static final int DURATION = Integer.getInteger("duration", 30);

  // The shoe category page: all 100 shoes on one page. Saves productId (the first shoe)
  HttpRequestActionBuilder shoePage = http("Shoe page")
      .get("/api/products")
      .queryParam("q", "shoe")
      .queryParam("size", 100)
      .check(jsonPath("$.content[0].id").saveAs("productId"));

  // Lookers open the shoe page, read it for 1 to 2 seconds, then open the first shoe
  ScenarioBuilder lookers = scenario("Lookers")
      .exec(shoePage).pause(1, 2).exec(ApiEndpoints.product);

  // Buyers log in, search, add the first result to the cart and check out
  ScenarioBuilder buyers = scenario("Buyers")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse)
      .exec(Cart.addProduct, Checkout.placeOrder);

  {
    // 2 of every 3 shoppers only look, 1 in 3 buys (4.5 per second -> 1.5 checkouts per second)
    setUp(
            lookers.injectOpen(constantUsersPerSec(ARRIVALS * 2 / 3).during(DURATION)),
            buyers.injectOpen(constantUsersPerSec(ARRIVALS / 3).during(DURATION)))
        .protocols(Protocols.SHOPLITE);
  }
}
