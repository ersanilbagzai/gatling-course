import { atOnceUsers, global, scenario, simulation } from "@gatling.io/core";
import * as chains from "./chains";
import { USERS } from "./config";
import { shoplite } from "./protocols";

// Appendix B.2: lecture 6.4's CheckoutJourneySimulation in TypeScript
export default simulation((setUp) => {
  // One scenario = one virtual user's journey. All four chains share its session
  const journey = scenario("Checkout journey")
    .exec(chains.login, chains.browse, chains.addProduct, chains.placeOrder)
    // A session function must RETURN a session: print, then hand the same session back
    .exec((session) => {
      console.log(`${session.get<string>("username")} ordered ${session.get<string>("productName")}: ${session.get<string>("orderId")}`);
      return session;
    });

  setUp(journey.injectOpen(atOnceUsers(USERS)))
    .protocols(shoplite)
    .assertions(global().failedRequests().count().is(0));
});
