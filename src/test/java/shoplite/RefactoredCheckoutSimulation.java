package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.chains.WebShop;
import shoplite.config.Settings;

public class RefactoredCheckoutSimulation extends Simulation {

  // Auth.login comes first: it also sets "username", which WebShop.login needs
  ScenarioBuilder journey = scenario("Refactored checkout")
      .group("Log in").on(Auth.login, WebShop.login)
      .group("Browse").on(Catalog.browse)
      .group("Buy").on(Cart.addProduct, WebShop.placeOrder, Checkout.verifyOrder);

  {
    setUp(journey.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
