package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.config.Settings;

public class WebCheckoutSimulation extends Simulation {

  // TODO 1: shoplite.endpoints.WebEndpoints: the six /shop requests of CorrelationSimulation
  // TODO 2: shoplite.chains.WebShop: three chains, login, addFirstResult and placeOrder
  // TODO 3: compose them below, between Auth.login and Checkout.verifyOrder
  ScenarioBuilder web = scenario("Web checkout journey")
      .exec(Auth.login);

  {
    setUp(web.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
