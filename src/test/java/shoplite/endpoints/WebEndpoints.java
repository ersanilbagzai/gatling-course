package shoplite.endpoints;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.http.HttpRequestActionBuilder;
import shoplite.config.Settings;

/** The HTML shop under /shop. Every page with a form hands out a fresh _csrf. */
public final class WebEndpoints {

  private WebEndpoints() {}

  // Saves csrf
  public static final HttpRequestActionBuilder loginPage = http("Login page")
      .get("/shop/login")
      .check(css("input[name=_csrf]", "value").saveAs("csrf"));

  // Reads #{username} and #{csrf}. The cookie jar keeps the login
  public static final HttpRequestActionBuilder formLogin = http("Form login")
      .post("/shop/login")
      .formParam("username", "#{username}")
      .formParam("password", Settings.PASSWORD)
      .formParam("_csrf", "#{csrf}")
      .check(css("h1").is("Products"));

  // Saves productId (the first result) and a fresh csrf
  public static final HttpRequestActionBuilder searchPage = http("Search page")
      .get("/shop/products").queryParam("q", Settings.SEARCH_TERM)
      .check(
          css("input[name=productId]", "value").saveAs("productId"),
          css("input[name=_csrf]", "value").saveAs("csrf"));

  // Reads #{searchTerm}. Saves productId (the first result) and a fresh csrf (lecture 10.4)
  public static final HttpRequestActionBuilder searchFor = http("Search page")
      .get("/shop/products").queryParam("q", "#{searchTerm}")
      .check(
          css("input[name=productId]", "value").saveAs("productId"),
          css("input[name=_csrf]", "value").saveAs("csrf"));

  // Reads #{productId} and #{csrf}. Gatling follows the redirect to the cart page
  public static final HttpRequestActionBuilder addToCart = http("Add to cart")
      .post("/shop/cart/add")
      .formParam("productId", "#{productId}")
      .formParam("_csrf", "#{csrf}")
      .check(css("h1").is("Your cart"));

  // The cart page: a header row plus one row per product, so two products = 3 rows (lecture 10.6)
  public static final HttpRequestActionBuilder cartPage = http("Cart page")
      .get("/shop/cart")
      .check(css("table tr").count().is(3));

  // Saves cartId and a fresh csrf
  public static final HttpRequestActionBuilder checkoutPage = http("Checkout page")
      .get("/shop/checkout")
      .check(
          css("input[name=cartId]", "value").saveAs("cartId"),
          css("input[name=_csrf]", "value").saveAs("csrf"));

  // Reads #{cartId} and #{csrf}. Saves orderId
  public static final HttpRequestActionBuilder placeOrder = http("Place order")
      .post("/shop/checkout")
      .formParam("cartId", "#{cartId}")
      .formParam("fullName", "Test Shopper")
      .formParam("address", "1 Test Street")
      .formParam("_csrf", "#{csrf}")
      .check(css("#orderId").saveAs("orderId"));
}
