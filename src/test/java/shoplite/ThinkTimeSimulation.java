package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import java.time.LocalTime;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class ThinkTimeSimulation extends Simulation {

  // Debug helper (lecture 3.2): print the clock, so we can see the gaps
  static ChainBuilder clock(String label) {
    return exec(session -> {
      System.out.println(LocalTime.now().withNano(0) + "  " + label);
      return session;
    });
  }

  // 1. Think time inside one visit: the shopper reads each page before the next click
  ChainBuilder browse =
      exec(clock("search"), ApiEndpoints.search)
          .pause(2)                          // fixed: always 2 s
          .exec(clock("product"), ApiEndpoints.product)
          .pause(1, 3)                       // uniform: any time from 1 to 3 s
          .exec(clock("search again"), ApiEndpoints.search)
          .pause(2, exponentialPauses)       // exponential: 2 s on average, often short, sometimes long
          .exec(clock("done browsing"));

  // 2. Pacing for a looping user: a new search starts every 5 s, however long the last one took
  ChainBuilder pacedSearches =
      repeat(3).on(
          pace(5),
          clock("paced search"),
          exec(ApiEndpoints.search));

  ScenarioBuilder shopper = scenario("Think time and pacing").exec(browse, pacedSearches);

  {
    PopulationBuilder shoppers = shopper.injectOpen(atOnceUsers(Settings.USERS));
    // -DnoPauses=true switches every pause off. pace is not a pause, so it stays
    setUp(Settings.NO_PAUSES ? shoppers.disablePauses() : shoppers).protocols(Protocols.SHOPLITE);
  }
}
