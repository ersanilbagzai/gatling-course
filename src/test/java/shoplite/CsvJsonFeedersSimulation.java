package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class CsvJsonFeedersSimulation extends Simulation {

  // CSV with a header line: the column "username" becomes the session key. Queue: each row once
  FeederBuilder<String> users = csv("data/users.csv");

  // CSV without a header line: we name the column ourselves (3.16). Random: rows may repeat
  FeederBuilder<String> searchTerms = csv("data/search_terms.csv").headers("searchTerm").random();

  // JSON array of objects: numbers stay numbers. Circular: back to the top at the end
  FeederBuilder<Object> featured = jsonFile("data/featured_products.json").circular();

  ScenarioBuilder shopper = scenario("CSV and JSON feeders")
      .feed(users)
      .exec(ApiEndpoints.login)
      .feed(searchTerms)
      .exec(http("Search by term")
          .get("/api/products").queryParam("q", "#{searchTerm}")
          .check(jsonPath("$.totalElements").ofInt().gt(0)))
      .pause(1)
      .feed(featured)
      .exec(http("Featured product")
          .get("/api/products/#{productId}")
          .check(jsonPath("$.name").isEL("#{expectedName}")));

  {
    // Never start more users than the file has rows: the queue would run dry
    int userCount = Math.min(Settings.USERS, users.recordsCount());
    setUp(shopper.injectOpen(atOnceUsers(userCount))).protocols(Protocols.SHOPLITE);
  }
}
