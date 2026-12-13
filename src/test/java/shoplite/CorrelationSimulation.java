package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelationSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Web shop checkout")
      .exec(session -> session.set("username", "user0001"))
      // 1. Log in with the form (lecture 4.5)
      .exec(http("Login page").get("/shop/login")
          .check(css("input[name=_csrf]", "value").saveAs("csrf")))
      .exec(http("Form login").post("/shop/login")
          .formParam("username", "#{username}")
          .formParam("password", "shoplite")
          .formParam("_csrf", "#{csrf}")
          .check(css("h1").is("Products")))
      // 2. Browse: search, take the first product id and a fresh token
      .exec(http("Search shoes").get("/shop/products").queryParam("q", "shoe")
          .check(
              css("input[name=productId]", "value").saveAs("productId"),
              css("input[name=_csrf]", "value").saveAs("csrf")))
      // 3. Add to cart: Gatling follows the redirect to the cart page
      .exec(http("Add to cart").post("/shop/cart/add")
          .formParam("productId", "#{productId}")
          .formParam("_csrf", "#{csrf}")
          .check(css("h1").is("Your cart"), css("#total").saveAs("cartTotal")))
      // 4. Checkout page: the cart id and a fresh token are hidden in the form
      .exec(http("Checkout page").get("/shop/checkout")
          .check(
              css("input[name=cartId]", "value").saveAs("cartId"),
              css("input[name=_csrf]", "value").saveAs("csrf")))
      // 5. Place the order, read the order id from the confirmation page
      .exec(http("Place order").post("/shop/checkout")
          .formParam("cartId", "#{cartId}")
          .formParam("fullName", "Test Shopper")
          .formParam("address", "1 Test Street")
          .formParam("_csrf", "#{csrf}")
          .check(css("#orderId").saveAs("orderId")))
      // 6. Prove it through the API: same order, same total
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Get order").get("/api/orders/#{orderId}")
          .header("Authorization", "Bearer #{token}")
          .check(jsonPath("$.status").is("PLACED"), jsonPath("$.total").isEL("#{cartTotal}")))
      .exec(session -> {
        System.out.println("productId=" + session.getString("productId")
            + " cartId=" + session.getString("cartId")
            + " orderId=" + session.getString("orderId")
            + " total=" + session.getString("cartTotal"));
        return session;
      });

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
