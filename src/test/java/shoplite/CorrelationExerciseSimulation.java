package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelationExerciseSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Correlation exercise")
      .exec(session -> session.set("username", "user0002"))
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      // TODO 5.7: search, add the 2nd shoe twice, checkout, read the order back
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
