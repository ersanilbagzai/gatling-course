import { constantUsersPerSec, details, getParameter, global, jsonPath, scenario, simulation } from "@gatling.io/core";
import { sse } from "@gatling.io/http";
import * as chains from "./chains";
import { shoplite } from "./protocols";

// Appendix B.4: lecture 13.7's SSE order tracker in TypeScript. SSE is part of @gatling.io/http
export default simulation((setUp) => {
  // rate=2 : shoppers arriving per second (default 2). duration=20 : seconds of arrivals (default 20)
  const rate = parseFloat(getParameter("rate", "2"));
  const duration = parseInt(getParameter("duration", "20"), 10);

  // Wait for the event that says SHIPPED (PLACED and PAID come first)
  const shipped = sse
    .checkMessage("Shipped")
    .matching(jsonPath("$.data.status").is("SHIPPED"))
    .check(jsonPath("$.data.orderId").isEL("#{orderId}"));

  const tracker = scenario("Order tracker")
    .exec(chains.login)
    .exitHereIfFailed()
    .exec(chains.browse, chains.addProduct, chains.placeOrder)
    .exitHereIfFailed()
    .exec(
      sse("Track order").get("/api/orders/#{orderId}/events").header("Authorization", "Bearer #{token}").await(10).on(shipped),
      sse("Close tracking").close()
    );

  setUp(tracker.injectOpen(constantUsersPerSec(rate).during(duration)))
    .protocols(shoplite)
    .assertions(
      global().failedRequests().count().is(0),
      details("Checkout").successfulRequests().count().is(Math.round(rate * duration))
    );
});
