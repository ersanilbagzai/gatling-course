package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import shoplite.chains.Auth;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

/**
 * Exercise 9.6: authenticated order history.
 *
 * Each shopper logs in (JWT) and places 5 orders. Today we read only the first page of
 * GET /api/orders (2 orders per page), so 3 of the 5 orders are never seen.
 *
 * TODO 1 (loop): keep asking for the next page until ShopLite says "last": true.
 * TODO 2 (collect): add every page's order ids to one list, historyIds.
 * TODO 3 (prove it): print "<user> read N of M orders", where M is totalElements.
 *
 * Run: ./mvnw gatling:test -Dgatling.simulationClass=shoplite.OrderHistorySimulation -Dusers=3
 */
public class OrderHistorySimulation extends Simulation {

  static final int ORDERS = 5;     // each shopper places 5 orders
  static final int PAGE_SIZE = 2;  // so the history has 3 pages: 2 + 2 + 1

  // Reads #{token}. Always page 0 for now
  HttpRequestActionBuilder historyPage = http("Order history")
      .get("/api/orders")
      .queryParam("page", 0)
      .queryParam("size", PAGE_SIZE)
      .header("Authorization", "Bearer #{token}")
      .check(jsonPath("$.content[*].orderId").findAll().saveAs("pageIds"));

  ScenarioBuilder history = scenario("Order history")
      .exec(Auth.login)
      .exitHereIfFailed()
      // Place ORDERS orders, each with one item: the product with my user number
      .exec(session -> session.set("productId", session.userId()))
      .repeat(ORDERS).on(exec(ApiEndpoints.addToCart, ApiEndpoints.checkout))
      // TODO 1 and 2: page through the whole history
      .exec(historyPage)
      // TODO 3: print how many orders we read
      ;

  {
    setUp(history.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
