package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 15.1: one 40-second run that gives every chart of the HTML report something to show. */
public class ReportTourSimulation extends Simulation {

  // -Dpeak=6 : open model, shoppers arriving per second at the top of the ramp (default 6)
  static final double PEAK = Double.parseDouble(System.getProperty("peak", "6"));

  // -DphaseSeconds=20 : how long the ramp lasts, and then how long the plateau lasts (default 20)
  static final int PHASE_SECONDS = Integer.getInteger("phaseSeconds", 20);

  // Shoppers: search and open the first product, 1 shopper in 5 buys it (inside a group
  // called "Buy"), then everyone clicks a deal link (about 1 click in 3 is a 404)
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(Catalog.browse).pause(1)
      .randomSwitch().on(
          percent(20.0).then(
              group("Buy").on(
                  exec(Auth.login, Cart.addProduct, Checkout.placeOrder))))
      .exec(Catalog.openDeal);

  // Stock checkers: a closed population. Always 2 inside; when one leaves, the next one enters
  ScenarioBuilder stockChecker = scenario("Stock checker")
      .exec(ApiEndpoints.search).pause(2);

  {
    setUp(
            shopper.injectOpen(
                rampUsersPerSec(1).to(PEAK).during(PHASE_SECONDS),
                constantUsersPerSec(PEAK).during(PHASE_SECONDS)),
            stockChecker.injectClosed(
                constantConcurrentUsers(2).during(PHASE_SECONDS * 2)))
        .protocols(Protocols.SHOPLITE);
  }
}
