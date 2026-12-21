package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class CorrelatedCheckoutSimulation extends Simulation {

  // Debugging only: print one value from this user's Session
  static Session show(Session session, String key) {
    System.out.println(key + " = " + session.getString(key));
    return session;
  }

  ScenarioBuilder scn = scenario("Correlated checkout")
      // Given: one shopper, logged in to the shop pages and to the API
      .exec(session -> session.set("username", "user0001"))
      .exec(http("Login page").get("/shop/login")
          .check(css("input[name=_csrf]", "value").saveAs("csrf")))
      .exec(http("Form login").post("/shop/login")
          .formParam("username", "#{username}")
          .formParam("password", "shoplite")
          .formParam("_csrf", "#{csrf}"))
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      // Our five steps go here
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
