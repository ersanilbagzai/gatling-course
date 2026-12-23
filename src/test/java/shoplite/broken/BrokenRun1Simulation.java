package shoplite.broken;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.Protocols;

/** Complaint: "The server team says the API answers in milliseconds. Our report says seconds." */
public class BrokenRun1Simulation extends Simulation {

  // A shopper looks at three products, like the mobile app does
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(http("Search products").get("/api/products").queryParam("q", "shoe"))
      .exec(session -> appDelay(session))
      .exec(http("Product details").get("/api/products/1"))
      .exec(session -> appDelay(session))
      .exec(http("Related product").get("/api/products/2"));

  {
    setUp(shopper.injectOpen(constantUsersPerSec(5).during(20))).protocols(Protocols.SHOPLITE);
  }

  // The mobile app waits a little between screens
  static Session appDelay(Session session) {
    try {
      Thread.sleep(500);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    return session;
  }
}
