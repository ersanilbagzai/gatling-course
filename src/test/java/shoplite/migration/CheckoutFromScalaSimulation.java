package shoplite.migration;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

/** Lecture 18.3: migration/scala/CheckoutScalaSimulation.scala translated to the Java SDK, line by line. */
public class CheckoutFromScalaSimulation extends Simulation {

  // Scala: val httpProtocol = http.baseUrl(...)  ->  a typed field; -DbaseUrl so we can point it elsewhere
  HttpProtocolBuilder httpProtocol = http
      .baseUrl(System.getProperty("baseUrl", "http://localhost:8080"))
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  // Scala: csv(...).circular  ->  Java needs the brackets: circular()
  FeederBuilder<String> users = csv("data/users.csv").circular();

  ScenarioBuilder scn = scenario("Checkout journey")
      .feed(users)
      .exec(http("API login")
          .post("/api/auth/login")
          // Scala """...""" and ${username}  ->  an escaped Java string and #{username}
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}"))
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Search products")
          .get("/api/products?q=shoe")
          .check(jsonPath("$.content[0].id").saveAs("productId")))
      .pause(1, 2)
      .exec(http("Product details").get("/api/products/#{productId}"))
      // Scala: exec { session => println(...); session }  ->  a Java lambda that RETURNS the session
      .exec(session -> {
        System.out.println(session.getString("username") + " picked product " + session.getString("productId"));
        return session;
      })
      // Scala: group("Buy") { ... }  ->  group("Buy").on(...)
      .group("Buy").on(
          exec(http("Add to cart")
              .post("/api/cart/items")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"productId\":#{productId},\"quantity\":1}"))
              .check(jsonPath("$.cartId").saveAs("cartId")))
          .pause(1)
          .exec(http("Checkout")
              .post("/api/checkout")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"cartId\":\"#{cartId}\"}"))
              // Scala: status.is(201)  ->  status() is a method in Java
              .check(status().is(201), jsonPath("$.orderId").saveAs("orderId")))
          .exec(http("Get order")
              .get("/api/orders/#{orderId}")
              .header("Authorization", "Bearer #{token}")
              .check(jsonPath("$.status").is("PLACED"))));

  {
    // Scala: rampUsers(5) during (5 seconds)  ->  rampUsers(5).during(5), seconds by default
    setUp(scn.injectOpen(rampUsers(5).during(5)))
        .protocols(httpProtocol)
        // Scala: global.failedRequests.percent.lt(1)  ->  every step is a method call, and 1.0 is a double
        .assertions(global().failedRequests().percent().lt(1.0));
  }
}
