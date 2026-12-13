package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.time.Duration;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

public class NewArrivalsSimulation extends Simulation {

  // ONE queue object for both scenarios. Gatling 3.16.1 ties the queue to this object, not to its name
  static final SharedQueueBuilder NEW_ARRIVALS = sharedQueue("newArrivals");

  // Merchants log in as user1991, user1992 ... The counter stops the run before user2001
  ChainBuilder merchantLogin =
      exec(counter("merchantNo").startingAt(1991).upTo(2001))
          .exec(session -> session.set("username", String.format("user%04d", session.getInt("merchantNo"))))
          .exec(ApiEndpoints.login);

  // Shoppers log in as user0001, user0002 ... and never reach the merchant accounts
  ChainBuilder shopperLogin =
      exec(counter("shopperNo").startingAt(1).upTo(1991))
          .exec(session -> session.set("username", String.format("user%04d", session.getInt("shopperNo"))))
          .exec(ApiEndpoints.login);

  // A merchant lists 3 new products, numbered 1000, 1001, ... across all merchants,
  // and puts each new id on the "new arrivals" queue
  ScenarioBuilder merchant = scenario("Merchant")
      .exec(merchantLogin)
      .repeat(3).on(
          exec(counter("sku").startingAt(1000))
              .exec(http("Create product")
                  .post("/api/products")
                  .header("Authorization", "Bearer #{token}")
                  .body(StringBody("{\"name\":\"New Arrival #{sku}\",\"category\":\"Mugs\","
                      + "\"price\":9.99,\"stock\":10}")).asJson()
                  .check(status().is(201), jsonPath("$.id").saveAs("newId")))
              .exec(NEW_ARRIVALS.put("#{newId}"))
              .pause(1));

  // A shopper takes one new id from the queue (waits up to 10 s), then buys it
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(shopperLogin)
      .exec(NEW_ARRIVALS.take("productId").timeout(Duration.ofSeconds(10)))
      .exitHereIfFailed()
      .exec(ApiEndpoints.product)
      .exec(Cart.addProduct, Checkout.placeOrder);

  {
    setUp(
            merchant.injectOpen(rampUsers(2).during(2)),
            shopper.injectOpen(rampUsers(6).during(6)))
        .protocols(Protocols.SHOPLITE);
  }
}
