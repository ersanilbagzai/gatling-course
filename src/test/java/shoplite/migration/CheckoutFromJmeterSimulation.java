package shoplite.migration;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.time.Duration;

/**
 * Lecture 18.2: migration/jmeter/checkout.jmx converted element by element, as the
 * gatling-convert-from-jmeter skill describes. A compilable starting point, not a finished test.
 */
public class CheckoutFromJmeterSimulation extends Simulation {

  // HTTP Request Defaults: ${__P(host,localhost)} and ${__P(port,8080)}
  private static final String HOST = System.getProperty("host", "localhost");
  private static final String PORT = System.getProperty("port", "8080");

  // HTTP Request Defaults + Header Manager "JSON headers"
  HttpProtocolBuilder httpProtocol = http
      .baseUrl("http://" + HOST + ":" + PORT)
      .contentTypeHeader("application/json")
      .acceptHeader("application/json");

  // CSV Data Set Config "Users": recycle = true, sharing mode = all threads
  FeederBuilder<String> users = csv("data/users.csv").circular();

  // One iteration of the Thread Group's body
  ChainBuilder iteration = feed(users)
      .exec(
          http("API login")
              .post("/api/auth/login")
              .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}"))
              // JSON Extractor "Save token", default NOT_FOUND
              .check(jsonPath("$.accessToken").withDefault("NOT_FOUND").saveAs("token")))
      .exec(
          http("Search products")
              .get("/api/products?q=shoe")
              .check(jsonPath("$.content[0].id").withDefault("NOT_FOUND").saveAs("productId")))
      // Uniform Random Timer "Read results": 1000 ms + up to 1000 ms, before "Product details"
      .pause(Duration.ofMillis(1000), Duration.ofMillis(2000))
      .exec(http("Product details").get("/api/products/#{productId}"))
      // Transaction Controller "Buy"
      .group("Buy").on(
          exec(
              http("Add to cart")
                  .post("/api/cart/items")
                  .header("Authorization", "Bearer #{token}")
                  .body(StringBody("{\"productId\":#{productId},\"quantity\":1}"))
                  .check(jsonPath("$.cartId").withDefault("NOT_FOUND").saveAs("cartId")))
          // Constant Timer "Look at cart": 1000 ms, before "Checkout"
          .pause(Duration.ofMillis(1000))
          .exec(
              http("Checkout")
                  .post("/api/checkout")
                  .header("Authorization", "Bearer #{token}")
                  .body(StringBody("{\"cartId\":\"#{cartId}\"}"))
                  .check(
                      // Response Assertion "Status 201"
                      status().is(201),
                      jsonPath("$.orderId").withDefault("NOT_FOUND").saveAs("orderId")))
          .exec(
              http("Get order")
                  .get("/api/orders/#{orderId}")
                  .header("Authorization", "Bearer #{token}")
                  // JSON Assertion "Status PLACED"
                  .check(jsonPath("$.status").is("PLACED"))));

  // Thread Group "Shoppers": loop count 4; on sample error, start next loop
  ScenarioBuilder shoppers = scenario("Shoppers")
      .repeat(4).on(exitBlockOnFail().on(iteration));

  {
    // Thread Group: 5 threads, ramp-up 5 s
    setUp(shoppers.injectOpen(rampUsers(5).during(5))).protocols(httpProtocol);
  }
}
