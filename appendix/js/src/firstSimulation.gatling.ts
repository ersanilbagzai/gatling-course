import { atOnceUsers, getEnvironmentVariable, getParameter, global, jsonPath, scenario, simulation } from "@gatling.io/core";
import { http, status } from "@gatling.io/http";

// Appendix B.1: lecture 2.3's first simulation, in TypeScript
export default simulation((setUp) => {
  // baseUrl=... on the command line wins, then the SHOPLITE_URL environment variable, then localhost:8080
  const baseUrl = getParameter("baseUrl", getEnvironmentVariable("SHOPLITE_URL", "http://localhost:8080"));

  const httpProtocol = http
    .baseUrl(baseUrl)
    .acceptHeader("application/json")
    .userAgentHeader("ShopLite-Gatling-Course");

  // Search, keep the first product id, then open that product
  const shopper = scenario("First TypeScript shopper")
    .exec(
      http("Search products")
        .get("/api/products?q=shoe")
        .check(status().is(200), jsonPath("$.content[0].id").saveAs("productId"))
    )
    .pause(1)
    .exec(
      http("Product details")
        .get("/api/products/#{productId}")
        .check(jsonPath("$.name").exists())
    );

  setUp(shopper.injectOpen(atOnceUsers(1)))
    .protocols(httpProtocol)
    .assertions(global().failedRequests().count().is(0));
});
