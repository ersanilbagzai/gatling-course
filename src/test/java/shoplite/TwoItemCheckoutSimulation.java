package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.WebShop;
import shoplite.config.Settings;
import shoplite.endpoints.WebEndpoints;

/** Lecture 10.6 solution: recorded/TwoItemCheckoutRecording, rebuilt from the suite's own parts. */
public class TwoItemCheckoutSimulation extends Simulation {

  // Recorded: user0002 for everybody. Now: one account per virtual user, each row once
  FeederBuilder<String> shoppers = csv("data/users.csv");

  // Recorded: "bag" then "shirt". Now: a basket of two different terms per user
  FeederBuilder<Object> baskets = jsonFile("data/baskets.json").random();

  // The recorded search + add block appeared twice: now one loop over the basket
  ScenarioBuilder twoItems = scenario("Two-item web checkout")
      .feed(shoppers)
      .exec(WebShop.login)
      .pause(1, 3)
      .feed(baskets)
      .foreach("#{searchTerms}", "searchTerm").on(
          exec(WebShop.addResultFor).pause(1, 3))
      .exec(WebEndpoints.cartPage)
      .exec(WebShop.placeOrder);

  {
    PopulationBuilder shoppersArrive =
        twoItems.injectOpen(atOnceUsers(Math.min(Settings.USERS, shoppers.recordsCount())));
    setUp(Settings.NO_PAUSES ? shoppersArrive.disablePauses() : shoppersArrive)
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
