package shoplite.endpoints;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.http.HttpRequestActionBuilder;

/** The HTML pages under /shop. One field per request. */
public final class WebEndpoints {

  // Saves csrf
  public static final HttpRequestActionBuilder loginPage = http("Login page")
      .get("/shop/login")
      .check(css("input[name=_csrf]", "value").saveAs("csrf"));

  // Reads #{username} and #{csrf}
  public static final HttpRequestActionBuilder formLogin = http("Form login")
      .post("/shop/login")
      .formParam("username", "#{username}")
      .formParam("password", "shoplite")
      .formParam("_csrf", "#{csrf}");

  // Saves a fresh csrf
  public static final HttpRequestActionBuilder checkoutForm = http("Checkout form")
      .get("/shop/checkout")
      .check(css("input[name=_csrf]", "value").saveAs("csrf"));

  // Reads #{cartId} and #{csrf}. Saves orderId
  public static final HttpRequestActionBuilder placeOrder = http("Place order")
      .post("/shop/checkout")
      .formParam("cartId", "#{cartId}")
      .formParam("fullName", "Test Shopper")
      .formParam("address", "1 Test Street")
      .formParam("_csrf", "#{csrf}")
      .check(css("#orderId").saveAs("orderId"));
}
