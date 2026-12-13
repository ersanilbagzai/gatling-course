package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.graphql.GraphQlDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.graphql.*;
import shoplite.config.Settings;

/** Lecture 13.4: the ShopLite catalogue over GraphQL, with the Gatling GraphQL SDK. */
public class CatalogGraphQlSimulation extends Simulation {

  // -DgqlUsers=5 : GraphQL shoppers (default 5, the most the free edition allows)
  static final int USERS = Integer.getInteger("gqlUsers", 5);

  // -Dduration=20 : seconds each shopper keeps browsing (default 20)
  static final int DURATION = Integer.getInteger("duration", 20);

  // Operations go to POST /graphql. An "errors" member in the answer makes the request KO
  GraphQlProtocolBuilder graphQl = graphql
      .endpoint("/graphql")
      .failOnErrors();

  // Saves productId (the first result)
  ChainBuilder search = exec(
      graphql.query("query SearchProducts($text: String, $first: Int) {"
              + " products(query: $text, first: $first) { id name price } }")
          .variable("text", Settings.SEARCH_TERM)
          .variable("first", 5)
          .check(
              graphql.data.jsonPath("$.products[*].id").count().is(5),
              graphql.data.jsonPath("$.products[0].id").saveAs("productId")));

  // Reads #{productId}
  ChainBuilder details = exec(
      graphql.query("query ProductDetails($id: ID!) {"
              + " product(id: $id) { name category price stock reviewCount } }")
          .variable("id", "#{productId}")
          .check(graphql.data.jsonPath("$.product.name").exists()));

  ScenarioBuilder shopper = scenario("GraphQL shopper")
      .during(DURATION).on(exec(search).pause(1).exec(details).pause(1));

  {
    setUp(shopper.injectOpen(rampUsers(USERS).during(5)))
        .protocols(Protocols.SHOPLITE, graphQl)
        .assertions(global().failedRequests().count().is(0L));
  }
}
