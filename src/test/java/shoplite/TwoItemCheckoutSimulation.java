package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.WebShop;
import shoplite.config.Settings;
import shoplite.endpoints.WebEndpoints;

public class TwoItemCheckoutSimulation extends Simulation {

  // Recorded: one user name for everybody. Now: one account per virtual user
  FeederBuilder<String> shoppers = csv("data/users.csv");

  // Recorded: the same two search words. Now: a basket of two different words per user
  FeederBuilder<Object> baskets = jsonFile("data/baskets.json").random();

  // The recording repeats "search, add to cart" two times. Now it is one loop over the basket
  ScenarioBuilder twoItems = scenario("Two-item web checkout")
      .feed(shoppers)
      .exec(WebShop.login)
      .pause(1, 3)
      .feed(baskets)
      .foreach("#{searchTerms}", "searchTerm").on(
          exec(WebShop.addResultFor).pause(1, 3))
      .exec(WebEndpoints.cartPage)
      .pause(1, 3)
      .exec(WebShop.placeOrder);

  {
    setUp(twoItems.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
