package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class CreateProductSimulation extends Simulation {

  // -Dusers=N sets the user count (default 1)
  int users = Integer.getInteger("users", 1);

  ScenarioBuilder scn = scenario("Create product")
      .exec(ShopLogin.signIn)
      // the create request goes here
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(users))).protocols(Protocols.SHOPLITE);
  }
}
