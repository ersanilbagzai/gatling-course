package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class DebugSimulation extends Simulation {

  // -Dusers=N sets the user count (default 1)
  int users = Integer.getInteger("users", 1);

  HttpProtocolBuilder httpProtocol = http
      .baseUrl("http://localhost:8080")
      .acceptHeader("application/json");

  ScenarioBuilder browse = scenario("Debug browse")
      .exec(http("Product 1").get("/api/products/1"))
      .exec(http("Product 2").get("/api/products/2"));

  {
    setUp(browse.injectOpen(atOnceUsers(users))).protocols(httpProtocol);
  }
}
