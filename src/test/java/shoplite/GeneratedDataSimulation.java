package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class GeneratedDataSimulation extends Simulation {

  static final List<String> CATEGORIES = List.of("Mugs", "Posters", "Stickers");

  // 1. A list built in Java: merchant accounts user1991 to user2000. Circular: back to the top
  FeederBuilder<Object> merchants = listFeeder(
      IntStream.rangeClosed(1991, 2000)
          .mapToObj(i -> Map.<String, Object>of("username", String.format("user%04d", i)))
          .collect(Collectors.toList()))
      .circular();

  // 2. A generated feeder: an endless stream of made-up products, one new record per feed
  Iterator<Map<String, Object>> newProducts =
      Stream.generate((Supplier<Map<String, Object>>) () -> {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            return Map.of(
                "productName", "Generated " + random.nextInt(100_000, 1_000_000),
                "category", CATEGORIES.get(random.nextInt(CATEGORIES.size())),
                "price", random.nextInt(500, 5_000) / 100.0,
                "stock", random.nextInt(1, 101));
          })
          .iterator();

  ScenarioBuilder merchant = scenario("Generated products")
      .feed(merchants)
      .exec(ApiEndpoints.login)
      .repeat(2).on(
          feed(newProducts)
              .exec(http("Create product")
                  .post("/api/products")
                  .header("Authorization", "Bearer #{token}")
                  .body(StringBody("{\"name\":\"#{productName}\",\"category\":\"#{category}\","
                      + "\"price\":#{price},\"stock\":#{stock}}")).asJson()
                  .check(status().is(201), jsonPath("$.name").isEL("#{productName}")))
              .pause(1));

  {
    setUp(merchant.injectOpen(rampUsers(Settings.USERS).during(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
