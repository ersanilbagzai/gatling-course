package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class OptionalChecksSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Tolerant checks")
      .exec(session -> session.set("username", "user0001"))
      // 1. A search that finds nothing: 200 with "content": []
      .exec(http("Search nothing").get("/api/products").queryParam("q", "zzzz")
          .check(
              jsonPath("$.content").exists(),
              jsonPath("$.content[*].id").count().is(0),
              jsonPath("$.content[0].id").optional().saveAs("productId")))
      .exec(session -> {
        System.out.println("productId on the notepad? " + session.contains("productId"));
        return session;
      })
      // 2. Two answers are both fine: 200 or 404
      .exec(http("Product 600").get("/api/products/600")
          .check(status().in(200, 404))
          .checkIf((response, session) -> response.status().code() == 200)
          .then(jsonPath("$.name").saveAs("name600")))
      // 3. Several saved values, checked together
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Add to cart").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":5,\"quantity\":2}")).asJson()
          .check(jsonPath("$.cartId").saveAs("cartId"), jsonPath("$.total").saveAs("cartTotal")))
      .exec(http("Checkout").post("/api/checkout")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
          .check(
              status().in(200, 201),
              jsonPath("$.total").saveAs("orderTotal"))
          .postCheck(session -> {
            String cart = session.getString("cartTotal");
            String order = session.getString("orderTotal");
            if (!order.equals(cart)) {
              throw new IllegalStateException("order total " + order + " is not the cart total " + cart);
            }
            return session;
          }))
      // 4. The product feed, in XML
      .exec(http("Product feed").get("/api/feed/products.xml")
          .queryParam("q", "shoe").queryParam("size", "2")
          .header("Accept", "application/xml")
          .check(
              xpath("//product").count().is(2),
              xpath("//product[1]/price/@currency").is("USD"),
              xpath("//product[1]/name").saveAs("xmlName"),
              xpath("//product[1]/@id").saveAs("xmlId")))
      .exec(session -> {
        System.out.println("from XML: " + session.getString("xmlId") + ", " + session.getString("xmlName"));
        return session;
      })
      .exec(http("Product from the feed").get("/api/products/#{xmlId}")
          .check(jsonPath("$.name").isEL("#{xmlName}")));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
