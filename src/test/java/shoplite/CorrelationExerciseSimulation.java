package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelationExerciseSimulation extends Simulation {

  ScenarioBuilder shopper = scenario("Correlation exercise")
      // Given: log in and save the token
      .exec(session -> session.set("username", "user0002"))
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      // 1. XML: the name of the first shoe in the feed
      .exec(http("XML feed").get("/api/feed/products.xml").queryParam("q", "shoe")
          .header("Accept", "application/xml")
          .check(xpath("//product[1]/name").saveAs("shoeName")))
      // 2. Filter: the id of the product with exactly this name
      .exec(http("Search shoes").get("/api/products").queryParam("q", "shoe")
          .check(jsonPath("$.content[?(@.name == '#{shoeName}')].id").saveAs("productId")))
      // 3. Nested: the name sits inside the first cart line, inside the items list
      .exec(http("Add to cart").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":#{productId},\"quantity\":2}")).asJson()
          .check(
              jsonPath("$.items[0].productName").isEL("#{shoeName}"),
              jsonPath("$.items[0].quantity").ofInt().is(2),
              jsonPath("$.cartId").saveAs("cartId")))
      // 4. Buy it. This also empties the cart, so the next run starts clean
      .exec(http("Checkout").post("/api/checkout")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
          .check(status().is(201), jsonPath("$.orderId").saveAs("orderId")))
      // Debugging only
      .exec(session -> {
        System.out.println(session.getString("shoeName") + ", id " + session.getString("productId")
            + ", order " + session.getString("orderId"));
        return session;
      });

  {
    setUp(shopper.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
