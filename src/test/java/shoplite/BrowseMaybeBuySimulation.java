package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

/**
 * Exercise 7.5: browse, then maybe buy.
 *
 * TODO 1 (browse): set "page" to 0, call ApiEndpoints.searchResults, then open every
 *   product it saved in #{productIds} with a foreach, thinking 1 to 2 s on each.
 * TODO 2 (buy): Catalog.openDeal is flaky (about 1 click in 3 is a 404). Give it up to
 *   3 tries, 1 s apart. If it still fails, the user leaves. Then add to cart and check out.
 * TODO 3 (maybe): only 30% of shoppers run the buy chain. The other 70% just leave.
 *
 * Run: ./mvnw gatling:test -Dgatling.simulationClass=shoplite.BrowseMaybeBuySimulation -Dusers=10
 */
public class BrowseMaybeBuySimulation extends Simulation {

  // TODO 1: browse
  ChainBuilder browse = exec(session -> session.set("page", 0));

  // TODO 2: buy (Catalog.openDeal with retries, then Cart.addProduct and Checkout.placeOrder)
  ChainBuilder buy = exec(Cart.addProduct, Checkout.placeOrder);

  ScenarioBuilder shopper = scenario("Browse then maybe buy")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(browse);
      // TODO 3: 30% of shoppers run the buy chain

  {
    setUp(shopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
