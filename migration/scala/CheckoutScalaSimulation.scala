package shoplite.migration

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

// Lecture 18.3: a Gatling 3.x-era Scala simulation (old ${} EL, Scala DSL), kept as the "before" picture.
// It is not compiled by this project. The Java translation is src/test/java/shoplite/migration/CheckoutFromScalaSimulation.java
class CheckoutScalaSimulation extends Simulation {

  val httpProtocol = http
    .baseUrl("http://localhost:8080")
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")

  val users = csv("data/users.csv").circular

  val scn = scenario("Checkout journey")
    .feed(users)
    .exec(http("API login")
      .post("/api/auth/login")
      .body(StringBody("""{"username":"${username}","password":"shoplite"}"""))
      .check(jsonPath("$.accessToken").saveAs("token")))
    .exec(http("Search products")
      .get("/api/products?q=shoe")
      .check(jsonPath("$.content[0].id").saveAs("productId")))
    .pause(1, 2)
    .exec(http("Product details").get("/api/products/${productId}"))
    .exec { session =>
      println(s"${session("username").as[String]} picked product ${session("productId").as[String]}")
      session
    }
    .group("Buy") {
      exec(http("Add to cart")
        .post("/api/cart/items")
        .header("Authorization", "Bearer ${token}")
        .body(StringBody("""{"productId":${productId},"quantity":1}"""))
        .check(jsonPath("$.cartId").saveAs("cartId")))
        .pause(1)
        .exec(http("Checkout")
          .post("/api/checkout")
          .header("Authorization", "Bearer ${token}")
          .body(StringBody("""{"cartId":"${cartId}"}"""))
          .check(status.is(201), jsonPath("$.orderId").saveAs("orderId")))
        .exec(http("Get order")
          .get("/api/orders/${orderId}")
          .header("Authorization", "Bearer ${token}")
          .check(jsonPath("$.status").is("PLACED")))
    }

  setUp(scn.inject(rampUsers(5) during (5 seconds)))
    .protocols(httpProtocol)
    .assertions(global.failedRequests.percent.lt(1))
}
