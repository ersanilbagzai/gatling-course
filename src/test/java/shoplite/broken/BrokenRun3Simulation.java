package shoplite.broken;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

/** Lecture 14.6, broken run 3: "Straight to ShopLite it is green; through the load balancer it is red." */
public class BrokenRun3Simulation extends Simulation {

  // -DlbUrl=... : the load balancer in front of ShopLite (default: ResetProxy on 8090)
  HttpProtocolBuilder viaLoadBalancer = http
      .baseUrl(System.getProperty("lbUrl", "http://localhost:8090"))
      .acceptHeader("application/json");

  // A browser opens a product page with 5 related products, reads for 3 seconds, opens one more
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(http("Product page").get("/api/products/1")
          .resources(
              http("Related 2").get("/api/products/2"),
              http("Related 3").get("/api/products/3"),
              http("Related 4").get("/api/products/4"),
              http("Related 5").get("/api/products/5"),
              http("Related 6").get("/api/products/6")))
      .pause(3)
      .exec(http("Next product").get("/api/products/7"));

  {
    setUp(shopper.injectOpen(constantUsersPerSec(3).during(15))).protocols(viaLoadBalancer);
  }
}
