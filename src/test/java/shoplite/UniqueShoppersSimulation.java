package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import java.util.Iterator;
import java.util.Map;
import java.util.stream.IntStream;
import shoplite.chains.Checkout;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class UniqueShoppersSimulation extends Simulation {

  // One record per shopper, used once: user0001 + product 1, user0002 + product 2 ...
  Iterator<Map<String, Object>> accounts =
      IntStream.rangeClosed(1, Settings.SHOPPERS)
          .mapToObj(i -> Map.<String, Object>of(
              "username", String.format("user%04d", i),
              "productId", (i - 1) % 500 + 1))
          .iterator();

  // Reads #{token}. Exactly one item: nobody else is shopping on my account
  HttpRequestActionBuilder myCart = http("My cart")
      .get("/api/cart")
      .header("Authorization", "Bearer #{token}")
      .check(jsonPath("$.items[*]").count().is(1));

  ScenarioBuilder shoppers = scenario("Unique shoppers")
      .feed(accounts)
      .exec(ApiEndpoints.login)
      .exitHereIfFailed()
      .exec(ApiEndpoints.addToCart, myCart, Checkout.placeOrder);

  {
    // About 10 shoppers per second: 10 shoppers take 1 s, 1,000 take 100 s
    setUp(shoppers.injectOpen(rampUsers(Settings.SHOPPERS).during(Math.max(1, Settings.SHOPPERS / 10))))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
