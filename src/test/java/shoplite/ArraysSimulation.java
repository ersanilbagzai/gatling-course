package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ArraysSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Arrays and filters")
      .exec(http("Search shirts").get("/api/products")
          .queryParam("q", "Shirt").queryParam("size", "5"))
      // array checks, print, then a random product
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
