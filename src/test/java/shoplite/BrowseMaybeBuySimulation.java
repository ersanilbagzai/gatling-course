package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class BrowseMaybeBuySimulation extends Simulation {

  // Browse: read the first page of results, open each product, think 1 to 2 s on each
  ChainBuilder browse =
      exec(session -> session.set("page", 0))
          .exec(ApiEndpoints.searchResults)
          .foreach("#{productIds}", "productId").on(
              exec(ApiEndpoints.product).pause(1, 2));

  // Buy: open a deal (the flaky step, up to 3 tries), then cart and checkout
  ChainBuilder buy =
      tryMax(3, "attempt").on(
              doIf(session -> session.getInt("attempt") > 0).then(pause(1)),
              Catalog.openDeal)
          .exitHereIfFailed()
          .exec(Cart.addProduct, Checkout.placeOrder);

  ScenarioBuilder shopper = scenario("Browse then maybe buy")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(browse)
      // 30% of shoppers buy. The other 70% match no branch and simply leave
      .randomSwitch().on(
          percent(30.0).then(buy));

  {
    setUp(shopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
