package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelatedCheckoutSimulation extends Simulation {

  // Debugging only: print one value from this user's Session
  static Session show(Session session, String key) {
    System.out.println(key + " = " + session.getString(key));
    return session;
  }

  ScenarioBuilder scn = scenario("Correlated checkout")
      // Given: one shopper, logged in to the shop pages and to the API
      .exec(session -> session.set("username", "user0001"))
      .exec(http("Login page").get("/shop/login")
          .check(css("input[name=_csrf]", "value").saveAs("csrf")))
      .exec(http("Form login").post("/shop/login")
          .formParam("username", "#{username}")
          .formParam("password", "shoplite")
          .formParam("_csrf", "#{csrf}"))
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      // Step 1. List products, save a random product ID
      .exec(http("List products").get("/api/products").queryParam("q", "shoe")
          .check(jsonPath("$.content[*].id").findRandom().saveAs("productId")))
      .exec(session -> show(session, "productId"))
      // Step 2. Add it to a cart, save the cart ID
      .exec(http("Add to cart").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"productId\":#{productId},\"quantity\":1}")).asJson()
          .check(jsonPath("$.cartId").saveAs("cartId")))
      .exec(session -> show(session, "cartId"))
      // Step 3. Open the checkout form, save its hidden token
      .exec(http("Checkout form").get("/shop/checkout")
          .check(css("input[name=_csrf]", "value").saveAs("csrf")))
      .exec(session -> show(session, "csrf"))
      // Step 4. Post the form with both values
      .exec(http("Place order").post("/shop/checkout")
          .formParam("cartId", "#{cartId}")
          .formParam("fullName", "Test Shopper")
          .formParam("address", "1 Test Street")
          .formParam("_csrf", "#{csrf}")
          // Step 5. Save and print the order ID
          .check(css("#orderId").saveAs("orderId")))
      .exec(session -> show(session, "orderId"))
      // Done means: the order is in ShopLite's own order list
      .exec(http("Order list").get("/api/orders")
          .header("Authorization", "Bearer #{token}")
          .check(jsonPath("$.content[?(@.orderId == '#{orderId}')].status").is("PLACED").saveAs("orderStatus")))
      .exec(session -> show(session, "orderStatus"));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
