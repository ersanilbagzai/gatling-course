package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import java.util.concurrent.ThreadLocalRandom;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** One hour of ShopLite's access log, as three populations. */
public class WorkloadModelSimulation extends Simulation {

  // Step 4: the think time after each page goes here
  ChainBuilder think = pause(1, 3);

  // Step 1: three chains
  ChainBuilder openProduct =
      exec(session -> session.set("productId", ThreadLocalRandom.current().nextInt(1, 501)))
          .exec(ApiEndpoints.product);

  // Browse: 3 requests
  ChainBuilder browse = exec(openProduct, think, openProduct, think, openProduct, think);

  // Search: 2 requests
  ChainBuilder search = exec(ApiEndpoints.search, think, ApiEndpoints.product, think);

  // Buy: 6 requests
  ChainBuilder buy =
      exec(Auth.login)
          .exitHereIfFailed()
          .exec(ApiEndpoints.search, think, ApiEndpoints.product, think)
          .exec(Cart.addProduct, Checkout.placeOrder);

  // -Dscale=2 : 1 = the hour as it was, 2 = twice the load (default 1)
  static final double SCALE = Double.parseDouble(System.getProperty("scale", "1"));

  // From the log: count in one hour / 3,600 seconds = arrivals per second
  static final double BROWSE_RATE = 4320 / 3600.0;
  static final double SEARCH_RATE = 1800 / 3600.0;
  static final double BUY_RATE = 1080 / 3600.0;

  {
    // Steps 2 and 3: three populations, open injection, a 30-second slice of the hour
    setUp(
        scenario("Browse").exec(browse).injectOpen(constantUsersPerSec(BROWSE_RATE * SCALE).during(30)),
        scenario("Search").exec(search).injectOpen(constantUsersPerSec(SEARCH_RATE * SCALE).during(30)),
        scenario("Buy").exec(buy).injectOpen(constantUsersPerSec(BUY_RATE * SCALE).during(30)))
        .protocols(Protocols.SHOPLITE)
        .slos(slo.requests().errorCount().is(0));
  }
}
