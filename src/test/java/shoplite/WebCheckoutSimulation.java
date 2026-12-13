package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Checkout;
import shoplite.chains.WebShop;
import shoplite.config.Settings;

public class WebCheckoutSimulation extends Simulation {

  // The web shop journey, built from chains. Auth and Checkout are reused from 6.4
  ScenarioBuilder web = scenario("Web checkout journey")
      .exec(Auth.login, WebShop.login, WebShop.addFirstResult, WebShop.placeOrder,
          Checkout.verifyOrder);

  {
    setUp(web.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
