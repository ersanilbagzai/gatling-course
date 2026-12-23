package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.config.Settings;

public class CheckoutJourneySimulation extends Simulation {

  // One scenario = one virtual user's journey. All four chains share its session
  ScenarioBuilder journey = scenario("Checkout journey")
      .exec(Auth.login, Catalog.browse, Cart.addProduct, Checkout.placeOrder);

  {
    setUp(journey.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
