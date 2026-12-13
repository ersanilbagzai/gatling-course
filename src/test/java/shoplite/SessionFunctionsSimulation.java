package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.time.Duration;

public class SessionFunctionsSimulation extends Simulation {

  // Think time between two product pages: "wait 1 second"
  ChainBuilder think = exec(session -> {
    try {
      Thread.sleep(1000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    return session;
  });

  ScenarioBuilder scn = scenario("Session functions")
      // 1. A function that returns a new session: user 1 views product 1, and so on
      .exec(session -> session.set("productId", (int) session.userId()))
      // 2. A function inside a request: the path is built in Java
      .exec(http("Product").get(session -> "/api/products/" + session.getInt("productId"))
          .check(jsonPath("$.price").ofDouble().saveAs("price")))
      // 3. Validate in Java: throw if the value makes no sense
      .exec(session -> {
        double price = session.getDouble("price");
        if (price <= 0) {
          throw new IllegalStateException("bad price " + price);
        }
        return session.set("productId", session.getInt("productId") + 5);
      })
      .exec(think)
      .exec(http("Product").get(session -> "/api/products/" + session.getInt("productId")))
      .exec(think)
      .exec(http("Product").get("/api/products/#{productId}"))
      .exec(think)
      .exec(http("Product").get("/api/products/#{productId}"));

  {
    setUp(scn.injectOpen(rampUsers(5).during(Duration.ofSeconds(1)))).protocols(Protocols.SHOPLITE);
  }
}
