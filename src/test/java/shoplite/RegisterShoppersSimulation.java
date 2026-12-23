package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.util.Iterator;
import java.util.Map;
import java.util.stream.IntStream;

public class RegisterShoppersSimulation extends Simulation {

  // -Dshoppers=1000 : how many shoppers to register (default 10)
  static final int SHOPPERS = Integer.getInteger("shoppers", 10);

  // -Drun=monday : goes into every user name, so two runs never clash
  static final String RUN = System.getProperty("run", "local");

  // Our own feeder: one record per shopper, for example shopper-monday-0001. Nothing repeats
  Iterator<Map<String, Object>> newShoppers =
      IntStream.rangeClosed(1, SHOPPERS)
          .mapToObj(i -> Map.<String, Object>of(
              "username", String.format("shopper-%s-%04d", RUN, i),
              "password", "secret-" + (100000 + i)))
          .iterator();

  ScenarioBuilder register = scenario("Register new shoppers")
      .feed(newShoppers)
      // 201 = created. 409 = this user name exists already
      .exec(http("Register")
          .post("/api/auth/register")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"#{password}\"}")).asJson()
          .check(status().is(201)))
      .exitHereIfFailed()
      // The proof: the new account can log in
      .exec(http("First login")
          .post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"#{password}\"}")).asJson()
          .check(jsonPath("$.accessToken").exists()));

  {
    // About 10 new shoppers per second: 10 take 1 second, 1,000 take 100 seconds
    setUp(register.injectOpen(rampUsers(SHOPPERS).during(Math.max(1, SHOPPERS / 10))))
        .protocols(Protocols.SHOPLITE);
  }
}
