package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.util.concurrent.ThreadLocalRandom;

public class LifecycleSimulation extends Simulation {

  static String randomUser() {
    return String.format("user%04d", ThreadLocalRandom.current().nextInt(1, 2001));
  }

  ScenarioBuilder scn = scenario("Lifecycle")
      // Run time: this lambda runs once for EVERY virtual user
      .exec(session -> session.set("username", randomUser()))
      .exec(session -> {
        System.out.println("user " + session.userId() + " logs in as " + session.getString("username"));
        return session;
      })
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson());

  {
    System.out.println("Building LifecycleSimulation");
    setUp(scn.injectOpen(atOnceUsers(3))).protocols(Protocols.SHOPLITE);
  }
}
