import { arrayFeeder, atOnceUsers, csv, global, jsonFile, jsonPath, scenario, simulation } from "@gatling.io/core";
import { http } from "@gatling.io/http";
import * as api from "./endpoints";
import * as chains from "./chains";
import { USERS } from "./config";
import { shoplite } from "./protocols";

// Appendix B.2: the feeders of Section 8 (lectures 8.2 and 8.7) in TypeScript.
// Files live in resources/: Gatling reads them, not Node, so no "fs" import is needed (or allowed)
export default simulation((setUp) => {
  // CSV with a header line: the column "username" becomes the session key. Queue (the default): each row once
  const users = csv("data/users.csv");

  // CSV without a header line: we name the column ourselves. Random: rows may repeat
  const searchTerms = csv("data/search_terms.csv").headers("searchTerm").random();

  // JSON array of objects: numbers stay numbers. Circular: back to the top at the end
  const featured = jsonFile("data/featured_products.json").circular();

  // Lecture 8.7: records built in code, one product per shopper, each used once. A plain array: no Java Iterator in JS
  const products = arrayFeeder(Array.from({ length: USERS }, (_, i) => ({ productId: (i % 500) + 1 })));

  const shopper = scenario("CSV, JSON and array feeders")
    .feed(users)
    .exec(api.login)
    .feed(searchTerms)
    .exec(
      http("Search by term")
        .get("/api/products")
        .queryParam("q", "#{searchTerm}")
        .check(jsonPath("$.totalElements").ofInt().gt(0))
    )
    .pause(1)
    .feed(featured)
    .exec(http("Featured product").get("/api/products/#{productId}").check(jsonPath("$.name").isEL("#{expectedName}")))
    // The array record overwrites productId: each shopper buys a different product
    .feed(products)
    .exec(chains.addProduct, chains.placeOrder)
    .exec((session) => {
      console.log(`${session.get<string>("username")} searched ${session.get<string>("searchTerm")}, bought product ${session.get<number>("productId")}`);
      return session;
    });

  // Never start more users than the CSV has rows: the queue would run dry
  setUp(shopper.injectOpen(atOnceUsers(Math.min(USERS, users.recordsCount()))))
    .protocols(shoplite)
    .assertions(global().failedRequests().count().is(0));
});
