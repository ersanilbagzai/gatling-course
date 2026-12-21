package shoplite.ci;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

/** Lecture 16.1: the checkout journey with a quality gate. One false assertion fails the build. */
public class CheckoutGateSimulation extends Simulation {

  // Log in, then two groups: "Browse" (search, product) and "Buy" (add to cart, checkout, get order)
  ScenarioBuilder shopper = scenario("Gated checkout")
      .exec(Auth.login)
      .exitHereIfFailed()
      .group("Browse").on(Catalog.browse)
      .group("Buy").on(Cart.addProduct, Checkout.placeOrder);

  {
    // Lecture 16.2: the load comes from GateParams (-Drate / GATE_RATE, -Dduration / GATE_DURATION)
    setUp(shopper.injectOpen(constantUsersPerSec(GateParams.RATE).during(GateParams.DURATION)))
        .protocols(Protocols.SHOPLITE)
        .slos(
            // Global: the whole run
            slo.requests().responseTime().percentile(95.0).lt(800),
            slo.requests().errorRatio().lt(1.0),
            // forAll: the same rule for every request on its own, so one bad request cannot hide
            slo.forEachRequest().errorRatio().lt(1.0),
            // details: one request, by its path. Checkout sits inside the "Buy" group
            slo.request("Buy", "Checkout").responseTime().percentile(95.0).lt(800),
            // Lecture 16.7: the regression budget. A healthy checkout is ~15 ms here, so 150 ms = 10x headroom.
            // The SLO above stays green on a checkout 20 times slower; this line goes red
            slo.request("Buy", "Checkout").responseTime().percentile(95.0).lt(150),
            // details: one group. Its time is the sum of its response times, without pauses
            slo.group("Buy").activeTime().percentile(95.0).lt(1500),
            // Throughput: did we really send the load we planned? (about 6 requests per shopper)
            slo.requests().throughput().gte(GateParams.RATE * 4));
  }
}
