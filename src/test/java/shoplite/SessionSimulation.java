package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class SessionSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Session model")
      // 1. Wrong: set() returns a NEW session, and we throw it away
      .exec(session -> {
        session.set("coupon", "SAVE10");
        return session;
      })
      // 2. Right: return the new session (set calls can be chained)
      .exec(session -> session
          .set("username", String.format("user%04d", session.userId()))
          .set("quantity", 2))
      // 3. New in 3.16: store an EL result as its own step
      .setInSession("#{randomUuid()}", "orderRef")
      // 4. Use a value in a request, save one from the response
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      // 5. Remove a value we no longer need
      .exec(session -> session.remove("token"))
      // 6. Read everything back, one line per user
      .exec(session -> {
        System.out.println("user " + session.userId()
            + ": coupon=" + session.getString("coupon")
            + " username=" + session.getString("username")
            + " quantity=" + session.getInt("quantity")
            + " orderRef=" + session.getString("orderRef")
            + " token? " + session.contains("token"));
        return session;
      });

  {
    setUp(scn.injectOpen(atOnceUsers(2))).protocols(Protocols.SHOPLITE);
  }
}
