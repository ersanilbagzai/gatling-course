package shoplite.upgrade;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;
import static io.gatling.javaapi.jdbc.JdbcDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

/** Lecture 18.4: a canary that touches four things the 3.15 and 3.16.1 release notes change. */
public class UpgradeCanarySimulation extends Simulation {

  HttpProtocolBuilder httpProtocol = http
      .baseUrl(System.getProperty("baseUrl", "http://localhost:8080"))
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  // Canary 1 (3.16.1 notes): jdbcFeeder. Accounts from an H2 copy of ShopLite's user table
  static final String DB_URL =
      "jdbc:h2:mem:shopdb;INIT=RUNSCRIPT FROM 'classpath:db/shoplite-users.sql'";
  FeederBuilder<Object> accounts = jdbcFeeder(
      DB_URL, "sa", "",
      "SELECT username AS \"username\" FROM app_user WHERE id > 1000 ORDER BY id");

  // Canary 2 (3.14 to 3.15 upgrade guide): forcing a feeder's loading mode with eager()
  FeederBuilder<String> terms = csv("data/terms.csv").eager().random();

  ScenarioBuilder shoppers = scenario("Upgrade canary")
      .feed(accounts)
      .feed(terms)
      .exec(http("API login")
          .post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}"))
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exitHereIfFailed()
      .exec(http("Search products")
          .get("/api/products").queryParam("q", "#{term}")
          .check(jsonPath("$.content[0].id").saveAs("productId")))
      .exec(http("Product details")
          .get("/api/products/#{productId}")
          // Canary 3 (3.16.1 notes): validate, deprecated in favour of verify
          .check(jsonPath("$.price").ofDouble().validate("price is positive", (price, session) -> {
            if (price <= 0) {
              throw new IllegalStateException("price is " + price);
            }
            return price;
          })))
      // Canary 4 (3.16.1 notes): loop bounds. The shopper buys while the budget lasts,
      // and each turn of the loop lowers the budget that bounds the loop
      .exec(session -> session.set("budget", 3))
      .repeat(session -> session.getInt("budget"), "i").on(
          exec(http("Add to cart")
              .post("/api/cart/items")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"productId\":#{productId},\"quantity\":1}"))
              .check(jsonPath("$.cartId").saveAs("cartId")))
          .exec(session -> session.set("budget", session.getInt("budget") - 1)))
      .exec(http("Checkout")
          .post("/api/checkout")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("{\"cartId\":\"#{cartId}\"}"))
          .check(status().is(201), jsonPath("$.itemCount").saveAs("itemCount")))
      .exec(session -> {
        System.out.println(session.getString("username") + " checked out " + session.getString("itemCount") + " items");
        return session;
      });

  {
    setUp(shoppers.injectOpen(atOnceUsers(5)))
        .protocols(httpProtocol)
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
