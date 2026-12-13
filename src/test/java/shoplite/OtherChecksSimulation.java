package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class OtherChecksSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Other checks")
      .exec(http("Login page").get("/shop/login"))
      // 1. checks on HTML, headers and cookies
      // 2. a redirect
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
