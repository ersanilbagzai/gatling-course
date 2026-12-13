package shoplite.broken;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.time.Duration;
import shoplite.Protocols;

/** Lecture 14.6, run 1 fixed: the app's wait between screens is a pause, not a sleep. */
public class BrokenRun1Simulation extends Simulation {

  // The mobile app waits a little between screens: pause() frees the thread while it waits
  ChainBuilder appDelay = pause(Duration.ofMillis(500));

  // A shopper looks at three products, like the mobile app does
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(http("Search products").get("/api/products").queryParam("q", "shoe"))
      .exec(appDelay)
      .exec(http("Product details").get("/api/products/1"))
      .exec(appDelay)
      .exec(http("Related product").get("/api/products/2"));

  {
    setUp(shopper.injectOpen(constantUsersPerSec(5).during(20))).protocols(Protocols.SHOPLITE);
  }
}
