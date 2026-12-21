package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class OtherChecksSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Other checks")
      .exec(http("Login page").get("/shop/login")
          .check(
              regex("name=\"_csrf\" value=\"([^\"]+)\"").saveAs("fieldByRegex"),
              css("input[name=_csrf]", "value").saveAs("fieldByCss"),
              header("Content-Type").is("text/html;charset=UTF-8"),
              headerRegex("Set-Cookie", "JSESSIONID=([^;]+)").saveAs("cookieFromHeader")))
      .exec(getCookieValue(CookieKey("JSESSIONID")))
      .exec(session -> {
        System.out.println("same field: " + session.getString("fieldByRegex").equals(session.getString("fieldByCss")));
        System.out.println("same cookie: " + session.getString("cookieFromHeader").equals(session.getString("JSESSIONID")));
        return session;
      })
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
