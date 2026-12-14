import { exec, getParameter, global, rampUsers, scenario, simulation } from "@gatling.io/core";
import { graphql } from "@gatling.io/graphql";
import { SEARCH_TERM } from "./config";
import { shoplite } from "./protocols";

// Appendix B.4: lecture 13.4's GraphQL catalogue in TypeScript (@gatling.io/graphql, since 3.16.1).
// Community Edition: 5 users and 5 minutes at most, as in Java
export default simulation((setUp) => {
  // gqlUsers=5 : GraphQL shoppers (default 5, the most the free edition allows). duration=20 : seconds of browsing
  const users = parseInt(getParameter("gqlUsers", "5"), 10);
  const duration = parseInt(getParameter("duration", "20"), 10);

  // Operations go to POST /graphql. An "errors" member in the answer makes the request KO
  const graphQl = graphql.endpoint("/graphql").failOnErrors();

  // Saves productId (the first result)
  const search = exec(
    graphql
      .query("query SearchProducts($text: String, $first: Int) { products(query: $text, first: $first) { id name price } }")
      .variable("text", SEARCH_TERM)
      .variable("first", 5)
      .check(
        graphql.data.jsonPath("$.products[*].id").count().is(5),
        graphql.data.jsonPath("$.products[0].id").saveAs("productId")
      )
  );

  // Reads #{productId}
  const details = exec(
    graphql
      .query("query ProductDetails($id: ID!) { product(id: $id) { name category price stock reviewCount } }")
      .variable("id", "#{productId}")
      .check(graphql.data.jsonPath("$.product.name").exists())
  );

  const shopper = scenario("GraphQL shopper").during(duration).on(exec(search).pause(1).exec(details).pause(1));

  setUp(shopper.injectOpen(rampUsers(users).during(5)))
    .protocols(shoplite, graphQl)
    .assertions(global().failedRequests().count().is(0));
});
