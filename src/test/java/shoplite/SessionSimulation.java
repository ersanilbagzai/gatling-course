package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.util.List;
import java.util.Map;

public class SessionSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Session and EL")
      .exec(session -> {
        return session
            .set("shopper", "user" + session.userId())
            .set("ids", List.of(5, 10, 15))
            .set("basket", Map.of("productId", 10, "quantity", 2));
      })
      .exec(session -> {
        System.out.println("shopper = " + session.getString("shopper"));
        return session;
      })
      .exec(http("Shopper").get("/api/products").header("X-Shopper", "#{shopper}"))
      .exec(http("First id").get("/api/products/#{ids(0)}"))
      .exec(http("Basket product").get("/api/products/#{basket.productId}"))
      .exec(http("Last id").get("/api/products/#{ids(-1)}"));

  {
    setUp(scn.injectOpen(atOnceUsers(2))).protocols(Protocols.SHOPLITE);
  }
}
