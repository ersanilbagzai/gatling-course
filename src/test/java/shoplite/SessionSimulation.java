package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.util.List;
import java.util.Map;

public class SessionSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Session and EL")
      .exec(session -> {
        session.set("shopper", "user" + session.userId());
        return session;
      })
      .exec(session -> {
        System.out.println("shopper = " + session.getString("shopper"));
        return session;
      })
      .exec(http("Product 1").get("/api/products/1"));

  {
    setUp(scn.injectOpen(atOnceUsers(2))).protocols(Protocols.SHOPLITE);
  }
}
