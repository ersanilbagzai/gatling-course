package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.util.concurrent.ThreadLocalRandom;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.config.Settings;

public class BrowseMaybeBuySimulation extends Simulation {

  // Given: the flaky step. ShopLite has 500 products and the link points at an id from 1 to 750,
  // so about 1 try in 3 is a 404
  ChainBuilder openDeal =
      exec(session -> session.set("productId", ThreadLocalRandom.current().nextInt(1, 751)))
          .exec(http("Open deal").get("/api/products/#{productId}"));

  // 1. A new visitor: no saved files, no cookies
  ChainBuilder freshVisitor = exec(flushHttpCache()).exec(flushCookieJar());

  // 2. Up to 3 tries, with 1 second before each retry. Still failed? This shopper goes home
  ChainBuilder buy =
      tryMax(3, "attempt").on(
              doIf(session -> session.getInt("attempt") > 0).then(pause(1)),
              openDeal)
          .exitHereIfFailed()
          .exec(Cart.addProduct, Checkout.placeOrder);

  // 3. Three visits. In each one everybody browses, and about 30% go on to buy
  ScenarioBuilder shopper = scenario("Browse, then maybe buy")
      .repeat(3).on(
          exec(freshVisitor)
              .exec(Auth.login)
              .exitHereIfFailed()
              .exec(Catalog.browse)
              .pause(1, 3)
              .randomSwitch().on(
                  percent(30.0).then(buy)));

  {
    setUp(shopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
