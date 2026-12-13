package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class LoopsSimulation extends Simulation {

  // 1. repeat: read the first 3 result pages. The counter "page" goes 0, 1, 2
  ChainBuilder firstPages =
      repeat(3, "page").on(
          exec(ApiEndpoints.searchResults).pause(1));

  // 2. foreach: open every product the last page listed. Each id lands in "productId"
  ChainBuilder openEachProduct =
      foreach("#{productIds}", "productId").on(
          exec(ApiEndpoints.product).pause(1));

  // 3. during: keep re-checking the last product we opened, for 5 seconds
  ChainBuilder watchProduct =
      during(5).on(
          exec(ApiEndpoints.product).pause(1, 2));

  // 4. asLongAs: keep paging until ShopLite says this was the last page
  ChainBuilder allPages =
      exec(session -> session.set("lastPage", false))
          .asLongAs(session -> !session.getBoolean("lastPage"), "page").on(
              exec(ApiEndpoints.searchResults));

  ScenarioBuilder shopper = scenario("Loops")
      .exec(firstPages, openEachProduct, watchProduct, allPages);

  {
    setUp(shopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
