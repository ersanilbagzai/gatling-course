package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class CreateProductSimulation extends Simulation {

  // -Dusers=N sets the user count (default 1)
  int users = Integer.getInteger("users", 1);

  ScenarioBuilder scn = scenario("Create product")
      .exec(ShopLogin.signIn)
      .exec(counter("mugNo").startingAt(1000))
      .exec(http("Create product")
          .post("/api/products")
          .header("Authorization", "Bearer #{token}")
          .header("X-Request-Id", "#{randomUuid()}")
          .body(ElFileBody("bodies/product.json")).asJson());

  {
    setUp(scn.injectOpen(atOnceUsers(users))).protocols(Protocols.SHOPLITE);
  }
}
