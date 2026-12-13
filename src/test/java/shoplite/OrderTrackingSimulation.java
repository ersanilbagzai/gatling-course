package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

/** Lecture 13.7 (exercise solution): every shopper places an order, then follows it on SSE until SHIPPED. */
public class OrderTrackingSimulation extends Simulation {

  // -Drate=2 : shoppers arriving per second (default 2)
  static final double RATE = Double.parseDouble(System.getProperty("rate", "2"));

  // -Dduration=20 : seconds of arrivals (default 20)
  static final int DURATION = Integer.getInteger("duration", 20);

  // Before the first user and after the last one: a clean ShopLite (lecture 12.2)
  @Override
  public void before() {
    System.out.println("before(): " + SetupTeardownSimulation.resetShopLite());
  }

  @Override
  public void after() {
    System.out.println("after(): " + SetupTeardownSimulation.resetShopLite());
  }

  // Wait for the event that says SHIPPED (PLACED and PAID come first)
  SseMessageCheck shipped = sse.checkMessage("Shipped")
      .matching(jsonPath("$.data.status").is("SHIPPED"))
      .check(jsonPath("$.data.orderId").isEL("#{orderId}"));

  ScenarioBuilder tracker = scenario("Order tracker")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse, Cart.addProduct, Checkout.placeOrder)
      .exitHereIfFailed()
      .exec(
          sse("Track order").get("/api/orders/#{orderId}/events")
              .header("Authorization", "Bearer #{token}")
              .await(10).on(shipped),
          sse("Close tracking").close());

  {
    setUp(tracker.injectOpen(constantUsersPerSec(RATE).during(DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(
            global().failedRequests().count().is(0L),
            details("Checkout").successfulRequests().count().is((long) (RATE * DURATION)));
  }
}
