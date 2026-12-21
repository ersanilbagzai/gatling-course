package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class HttpDslSimulation extends Simulation {

  ScenarioBuilder scn = scenario("HTTP requests")
      .exec(http("Search shoes")
          .get("/api/products")
          .queryParam("q", "shoe")
          .queryParam("size", 5)
          .header("X-Request-Source", "Gatling-Course"))
      .exec(http("Product 1").get("/api/products/1"))
      .exec(http("Reset test data").post("/api/admin/reset"))
      .exec(http("Add to wishlist").put("/api/wishlist/5"))
      .exec(http("Remove from wishlist").delete("/api/wishlist/5"));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
