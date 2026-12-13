package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class OtherChecksSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Other checks")
      .exec(http("Login page").get("/shop/login")
          .check(
              header("Content-Type").is("text/html;charset=UTF-8"),
              headerRegex("Set-Cookie", "JSESSIONID=([^;]+)").saveAs("cookieFromHeader"),
              css("input[name=_csrf]", "value").saveAs("csrf"),
              regex("name=\"_csrf\" value=\"([^\"]+)\"").saveAs("csrfByRegex")))
      .exec(getCookieValue(CookieKey("JSESSIONID")))
      .exec(session -> {
        System.out.println("same csrf: " + session.getString("csrf").equals(session.getString("csrfByRegex")));
        System.out.println("same cookie: " + session.getString("JSESSIONID").equals(session.getString("cookieFromHeader")));
        return session;
      })
      .exec(http("Products (logged out)").get("/shop/products")
          .disableFollowRedirect()
          .check(status().is(302), header("Location").is("/shop/login")))
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
