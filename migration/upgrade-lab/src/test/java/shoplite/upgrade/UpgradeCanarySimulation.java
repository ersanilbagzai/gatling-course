package shoplite.upgrade;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;
import static io.gatling.javaapi.jdbc.JdbcDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

/** Lecture 18.4: the canary after the upgrade to 3.16.1: four changes, each one from the upgrade guide or release notes. */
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

  // Canary 2 (3.14 to 3.15 upgrade guide): eager() and batch() are gone. Gatling picks the loading mode itself
  FeederBuilder<String> terms = csv("data/terms.csv").random();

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
          // Canary 3 (3.16.1 notes): verify replaces the deprecated validate. Return an error message, or null when OK
          .check(jsonPath("$.price").ofDouble().verify("price is positive",
              (price, session) -> price == null || price <= 0 ? "price is " + price : null)))
      // Canary 4 (3.16.1 notes): repeat now reads its bound once. "While the budget lasts" is a condition,
      // checked before every turn, so say it with asLongAs
      .exec(session -> session.set("budget", 3))
      .asLongAs(session -> session.getInt("budget") > 0).on(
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
