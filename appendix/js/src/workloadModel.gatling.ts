import { constantUsersPerSec, exec, getParameter, global, scenario, simulation } from "@gatling.io/core";
import * as api from "./endpoints";
import * as chains from "./chains";
import { shoplite } from "./protocols";

// Appendix B.3: lecture 11.6's workload model (Section 1.5) as three populations, in TypeScript
export default simulation((setUp) => {
  // arrivals=2 : new sessions per second, all journeys together (model: 10, demo default: 2)
  const arrivals = parseFloat(getParameter("arrivals", "2"));
  // duration=30 : seconds of steady arrivals (model: 1200 for a 20-minute test, demo default: 30)
  const duration = parseInt(getParameter("duration", "30"), 10);
  // thinkMin=1 thinkMax=3 : seconds a shopper reads a page (model: 10 to 18, demo default: 1 to 3)
  const thinkMin = parseInt(getParameter("thinkMin", "1"), 10);
  const thinkMax = parseInt(getParameter("thinkMax", "3"), 10);

  // The scenario mix from Section 1.5: of every 100 arrivals, 60 browse, 25 search, 15 buy
  const BROWSE = 0.6;
  const SEARCH = 0.25;
  const BUY = 0.15;

  // Browse: open three products from the catalog, reading each one. Math.random is plain JavaScript: allowed
  const openRandomProduct = exec((session) => session.set("productId", 1 + Math.floor(Math.random() * 500))).exec(api.product);

  const browse = scenario("Browse")
    .exec(openRandomProduct)
    .pause(thinkMin, thinkMax)
    .exec(openRandomProduct)
    .pause(thinkMin, thinkMax)
    .exec(openRandomProduct);

  // Search: search, read the results, open the first product, then read it
  const search = scenario("Search").exec(chains.browse).pause(thinkMin, thinkMax);

  // Buy: log in, find a product, add it to the cart, check out
  const buy = scenario("Buy")
    .exec(chains.login)
    .exitHereIfFailed()
    .exec(chains.browse)
    .pause(thinkMin, thinkMax)
    .exec(chains.addProduct, chains.placeOrder);

  // One population per journey, each arriving at its share of the total rate (open model)
  setUp(
    browse.injectOpen(constantUsersPerSec(arrivals * BROWSE).during(duration)),
    search.injectOpen(constantUsersPerSec(arrivals * SEARCH).during(duration)),
    buy.injectOpen(constantUsersPerSec(arrivals * BUY).during(duration))
  )
    .protocols(shoplite)
    .assertions(global().failedRequests().count().is(0));
});
