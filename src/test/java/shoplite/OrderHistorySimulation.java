package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import java.util.ArrayList;
import java.util.List;
import shoplite.chains.Auth;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class OrderHistorySimulation extends Simulation {

  static final int ORDERS = 5;     // each shopper places 5 orders
  static final int PAGE_SIZE = 2;  // so the history has 3 pages: 2 + 2 + 1

  // Reads #{token} and #{page}. Saves this page's ids, the total, and whether it is the last page
  HttpRequestActionBuilder historyPage = http("Order history")
      .get("/api/orders")
      .queryParam("page", "#{page}")
      .queryParam("size", PAGE_SIZE)
      .header("Authorization", "Bearer #{token}")
      .check(
          jsonPath("$.content[*].orderId").findAll().saveAs("pageIds"),
          jsonPath("$.totalElements").ofInt().saveAs("total"),
          jsonPath("$.last").ofBoolean().saveAs("lastPage"));

  // Add this page's ids to the list of everything read so far
  ChainBuilder collect = exec(session -> {
    List<String> all = new ArrayList<>(session.getList("historyIds"));
    all.addAll(session.getList("pageIds"));
    return session.set("historyIds", all);
  });

  // Keep paging until ShopLite says this was the last page (the 7.2 pattern)
  ChainBuilder readWholeHistory =
      exec(session -> session.set("lastPage", false).set("historyIds", List.of()))
          .asLongAs(session -> !session.getBoolean("lastPage"), "page").on(
              exec(historyPage).exitHereIfFailed().exec(collect));

  ScenarioBuilder history = scenario("Order history")
      .exec(Auth.login)
      .exitHereIfFailed()
      // Place ORDERS orders, each with one item: the product with my user number
      .exec(session -> session.set("productId", session.userId()))
      .repeat(ORDERS).on(exec(ApiEndpoints.addToCart, ApiEndpoints.checkout))
      .exec(readWholeHistory)
      .exec(session -> {
        System.out.println(session.getString("username") + " read "
            + session.getList("historyIds").size() + " of " + session.getInt("total") + " orders");
        return session;
      });

  {
    setUp(history.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
