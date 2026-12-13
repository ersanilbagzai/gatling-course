package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.util.concurrent.ThreadLocalRandom;

/** Lecture 14.1: budget shoppers open random products and only accept prices up to 100. */
public class ReadingErrorsSimulation extends Simulation {

  // -Drate=5 : budget shoppers arriving per second (default 5)
  static final double RATE = Double.parseDouble(System.getProperty("rate", "5"));

  // -Dduration=10 : seconds of arrivals (default 10)
  static final int DURATION = Integer.getInteger("duration", 10);

  ScenarioBuilder budgetShopper = scenario("Budget shopper")
      .exec(session -> session.set("productId", ThreadLocalRandom.current().nextInt(1, 521)))
      .exec(http("Budget product")
          .get("/api/products/#{productId}")
          .check(jsonPath("$.price").ofDouble().lte(100.0)
              .name("Budget price")
              .logActualValueInError(false)));

  {
    setUp(budgetShopper.injectOpen(constantUsersPerSec(RATE).during(DURATION)))
        .protocols(Protocols.SHOPLITE);
  }
}
