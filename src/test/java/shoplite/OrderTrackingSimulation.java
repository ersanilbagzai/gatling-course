package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

/** Lecture 13.7 (exercise starter): every shopper places an order. Tracking is still missing. */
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

  // TODO 1: a check that waits for the event whose status is SHIPPED

  ScenarioBuilder tracker = scenario("Order tracker")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse, Cart.addProduct, Checkout.placeOrder);
      // TODO 2: open GET /api/orders/#{orderId}/events, wait for SHIPPED, then close the stream

  {
    setUp(tracker.injectOpen(constantUsersPerSec(RATE).during(DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(
            global().failedRequests().count().is(0L),
            details("Checkout").successfulRequests().count().is((long) (RATE * DURATION)));
  }
}
