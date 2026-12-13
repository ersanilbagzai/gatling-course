package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class HttpDslSimulation extends Simulation {

  // What one virtual user does (it grows in lectures 4.2 to 4.4)
  ScenarioBuilder scn = scenario("HTTP DSL")
      .exec(http("Search shoes")
          .get("/api/products")
          .queryParam("q", "shoe")
          .queryParam("size", 5)
          .header("X-Request-Source", "Gatling-Course"))
      .exec(http("Product 1").get("/api/products/1"));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
