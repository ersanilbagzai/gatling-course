package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class FormsSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Forms and uploads")
      .exec(ShopLogin.openLoginPage)
      // the form and the upload go here
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
