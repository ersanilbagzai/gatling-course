package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 12.3: one user picks the deal, 15 others share it, and we count what they did. */
public class FlashSaleSimulation extends Simulation {

  // Gatling 3.16 shared queue: the deal desk puts ONE product id, everybody peeks at it
  static final SharedQueueBuilder DEAL = sharedQueue("deal");

  // Plain Java, shared by every virtual user on this machine: must be thread-safe
  static final Map<String, String> ORDERS = new ConcurrentHashMap<>();
  static final Set<String> DEALS_SEEN = ConcurrentHashMap.newKeySet();
  static final AtomicInteger VIEWS = new AtomicInteger();

  // One user finds today's deal (the first search result) and publishes it
  ScenarioBuilder dealDesk = scenario("Deal desk")
      .exec(ApiEndpoints.search)
      .exec(DEAL.put("#{productId}"));

  // Buyers read the deal without removing it, buy it, and write down their order
  ScenarioBuilder buyer = scenario("Deal buyer")
      .exec(DEAL.peek("productId"))
      .exitHereIfFailed()
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Cart.addProduct, Checkout.placeOrder)
      .exec(session -> {
        ORDERS.put(session.getString("username"), session.getString("orderId"));
        DEALS_SEEN.add(session.getString("productId"));
        return session;
      });

  // Watchers read the same deal and look at it three times
  ScenarioBuilder watcher = scenario("Deal watcher")
      .exec(DEAL.peek("productId"))
      .exitHereIfFailed()
      .repeat(3).on(
          exec(ApiEndpoints.product)
              .exec(session -> {
                VIEWS.incrementAndGet();
                DEALS_SEEN.add(session.getString("productId"));
                return session;
              })
              .pause(1));

  // Runs after the last user: the shared structures hold everybody's results
  @Override
  public void after() {
    System.out.println("after(): " + ORDERS.size() + " orders, " + VIEWS.get()
        + " deal views, products seen " + DEALS_SEEN);
  }

  {
    setUp(
        dealDesk.injectOpen(atOnceUsers(1))
            .andThen(
                buyer.injectOpen(atOnceUsers(5)),
                watcher.injectOpen(atOnceUsers(10))))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
