import {
  constantUsersPerSec,
  details,
  forAll,
  getEnvironmentVariable,
  getParameter,
  global,
  scenario,
  simulation
} from "@gatling.io/core";
import * as chains from "./chains";
import { shoplite } from "./protocols";

// Appendix B.3: lecture 16.1's quality gate in TypeScript. One false assertion makes "npx gatling run" exit with code 1
export default simulation((setUp) => {
  // rate=1.5 or GATE_RATE=1.5 : checkout shoppers arriving per second (default 1.5, our SLO load)
  const rate = parseFloat(getParameter("rate", getEnvironmentVariable("GATE_RATE", "1.5")));
  // duration=30 or GATE_DURATION=30 : seconds of load (default 30)
  const duration = parseInt(getParameter("duration", getEnvironmentVariable("GATE_DURATION", "30")), 10);

  // Log in, then two groups: "Browse" (search, product) and "Buy" (add to cart, checkout, get order)
  const shopper = scenario("Gated checkout")
    .exec(chains.login)
    .exitHereIfFailed()
    .group("Browse")
    .on(chains.browse)
    .group("Buy")
    .on(chains.addProduct, chains.placeOrder);

  setUp(shopper.injectOpen(constantUsersPerSec(rate).during(duration)))
    .protocols(shoplite)
    .assertions(
      // Global: the whole run. In JavaScript every number is a number: 1 and 1.0 are the same
      global().responseTime().percentile(95).lt(800),
      global().failedRequests().percent().lt(1),
      // forAll: the same rule for every request on its own, so one bad request cannot hide
      forAll().failedRequests().percent().lt(1),
      // details: one request, by its path. Checkout sits inside the "Buy" group
      details("Buy", "Checkout").responseTime().percentile(95).lt(800),
      // details: one group. Its time is the sum of its response times, without pauses
      details("Buy").responseTime().percentile(95).lt(1500),
      // Throughput: did we really send the load we planned? (about 6 requests per shopper)
      global().requestsPerSec().gte(rate * 4)
    );
});
