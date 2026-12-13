package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.util.concurrent.ThreadLocalRandom;

public class LifecycleSimulation extends Simulation {

  static String randomUser() {
    return String.format("user%04d", ThreadLocalRandom.current().nextInt(1, 2001));
  }

  // Build time: this line runs once, when Gatling creates the simulation
  String username = randomUser();

  ScenarioBuilder scn = scenario("Lifecycle")
      .exec(session -> {
        System.out.println("user " + session.userId() + " logs in as " + username);
        return session;
      })
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"" + username + "\",\"password\":\"shoplite\"}")).asJson());

  {
    System.out.println("Building LifecycleSimulation");
    setUp(scn.injectOpen(atOnceUsers(3))).protocols(Protocols.SHOPLITE);
  }
}
