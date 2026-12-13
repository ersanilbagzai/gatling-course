package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class FormsSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Forms and uploads")
      .exec(session -> session.set("username", "user0001"))
      // form login, then image upload
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
