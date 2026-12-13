package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.chains.WebShop;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 12.1: two kinds of shoppers at once, each with its own protocol and its own accounts. */
public class ParallelScenariosSimulation extends Simulation {

  // -DapiRate=1 : mobile-app shoppers arriving per second (default 1)
  static final double API_RATE = Double.parseDouble(System.getProperty("apiRate", "1"));

  // -DwebRate=0.5 : browser shoppers arriving per second (default 0.5)
  static final double WEB_RATE = Double.parseDouble(System.getProperty("webRate", "0.5"));

  // -Dduration=20 : seconds of arrivals for both populations (default 20)
  static final int DURATION = Integer.getInteger("duration", 20);

  // The browser's protocol: same base URL, asks for HTML and downloads the page's CSS like a browser
  HttpProtocolBuilder browser = Protocols.SHOPLITE
      .acceptHeader("text/html,application/xhtml+xml")
      .inferHtmlResources();

  // App shoppers use accounts user0001 to user1000
  ChainBuilder appAccount =
      exec(counter("appNo").startingAt(1).upTo(1001))
          .exec(session -> session.set("username", String.format("user%04d", session.getInt("appNo"))));

  // Browser shoppers use accounts user1001 to user1990 (user1991 and up are the merchants)
  ChainBuilder webAccount =
      exec(counter("webNo").startingAt(1001).upTo(1991))
          .exec(session -> session.set("username", String.format("user%04d", session.getInt("webNo"))));

  ScenarioBuilder appShopper = scenario("App shopper")
      .exec(appAccount)
      .group("App").on(
          exec(ApiEndpoints.login)
              .exitHereIfFailed()
              .exec(Catalog.browse, Cart.addProduct, Checkout.placeOrder));

  ScenarioBuilder webShopper = scenario("Web shopper")
      .exec(webAccount)
      .group("Web").on(
          exec(WebShop.login)
              .exitHereIfFailed()
              .exec(WebShop.addFirstResult, WebShop.placeOrder));

  {
    setUp(
        appShopper.injectOpen(constantUsersPerSec(API_RATE).during(DURATION))
            .protocols(Protocols.SHOPLITE),
        webShopper.injectOpen(constantUsersPerSec(WEB_RATE).during(DURATION))
            .protocols(browser))
        .assertions(global().failedRequests().count().is(0L));
  }
}
