package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class JsonExtractSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Extract JSON")
      .exec(http("Search shirts").get("/api/products")
          .queryParam("q", "Shirt").queryParam("size", "5"))
      // 1. extract, 2. print, 3. chain the next call
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
