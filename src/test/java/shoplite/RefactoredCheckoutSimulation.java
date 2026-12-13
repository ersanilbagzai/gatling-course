package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.WebShop;
import shoplite.config.Settings;

/** Lecture 10.4: recorded/WebCheckoutRecording, rebuilt from the suite's own parts. */
public class RefactoredCheckoutSimulation extends Simulation {

  // Recorded: user0001 for everybody. Now: one account per virtual user, each row once
  FeederBuilder<String> shoppers = csv("data/users.csv");

  // Recorded: "shoe" every time. Now: any of the 5 terms
  FeederBuilder<String> searchTerms = csv("data/search_terms.csv").headers("searchTerm").random();

  // request_0..5 became named endpoints with checks; _csrf, productId and cartId come from the pages.
  // The recorded pauses (3, 2, 4, 2, 5 s) were one person's timing: now ranges around them
  ScenarioBuilder checkout = scenario("Web checkout from a recording")
      .feed(shoppers)
      .exec(WebShop.login)
      .pause(1, 3)
      .feed(searchTerms)
      .exec(WebShop.addResultFor)
      .pause(1, 3)
      .exec(WebShop.placeOrder);

  {
    // Never more users than accounts in the file (8.2). -DnoPauses=true for a quick smoke run (7.1)
    PopulationBuilder shoppersArrive =
        checkout.injectOpen(atOnceUsers(Math.min(Settings.USERS, shoppers.recordsCount())));
    setUp(Settings.NO_PAUSES ? shoppersArrive.disablePauses() : shoppersArrive)
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
