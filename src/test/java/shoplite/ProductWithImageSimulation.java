package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ProductWithImageSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Create product with image")
      .exec(session -> session.set("username", "user0001"))
      // TODO 4.8: login, then create a product, upload its image and read it back
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
