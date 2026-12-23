package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

public class OrderTrackingLoadSimulation extends Simulation {

  static final int RATE = 2;       // new shoppers per second
  static final int DURATION = 20;  // seconds of arrivals, so 2 x 20 = 40 orders

  // One check for one event: right status, and it is about MY order
  static SseMessageCheck status(String expected) {
    return sse.checkMessage(expected)
        .check(
            jmesPath("event").is("status"),
            jmesPath("data.status").is(expected),
            jmesPath("data.orderId").isEL("#{orderId}"));
  }

  ScenarioBuilder tracker = scenario("Order tracker")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse, Cart.addProduct, Checkout.placeOrder)
      .exitHereIfFailed()
      .exec(
          // Open the stream. The first event must be PLACED
          sse("Track order").get("/api/orders/#{orderId}/events")
              .header("Authorization", "Bearer #{token}")
              .await(5).on(status("PLACED")),
          // Send nothing, only listen: PAID, then SHIPPED
          sse("Wait for shipping").setCheck()
              .await(5).on(status("PAID"), status("SHIPPED")),
          sse("Stop tracking").close());

  {
    setUp(tracker.injectOpen(constantUsersPerSec(RATE).during(DURATION)))
        .protocols(Protocols.SHOPLITE)
        .slos(
            slo.requests().errorCount().is(0),
            slo.request("Checkout").successCount().is((long) RATE * DURATION));
  }
}
