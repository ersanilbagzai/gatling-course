package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class JwtSessionSimulation extends Simulation {

  // A long visit: each user logs in once, then opens the cart 5 times, 2 s apart.
  // Before each call, the token is refreshed if it is about to expire
  ScenarioBuilder longVisit = scenario("Long visit")
      .exec(Auth.login)
      .exitHereIfFailed()
      .repeat(5).on(
          exec(Auth.refreshIfExpiring)
              .exec(ApiEndpoints.myCart)
              .pause(2));

  {
    // No Authorization header on the protocol: the login request has no token yet.
    // Each endpoint that needs one sends "Bearer #{token}" itself
    setUp(longVisit.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
