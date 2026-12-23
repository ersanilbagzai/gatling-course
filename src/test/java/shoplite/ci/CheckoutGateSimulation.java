package shoplite.ci;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

public class CheckoutGateSimulation extends Simulation {

  ScenarioBuilder shopper = scenario("Gated checkout")
      .exec(Auth.login)
      .exitHereIfFailed()
      .group("Browse").on(Catalog.browse)
      .group("Buy").on(Cart.addProduct, Checkout.placeOrder);

  {
    setUp(shopper.injectOpen(constantUsersPerSec(GateParams.RATE).during(GateParams.DURATION)))
        .protocols(Protocols.SHOPLITE)
        .slos(
            slo.requests().responseTime().percentile(95.0).lt(800),
            slo.requests().errorRatio().lt(1.0));
  }
}
