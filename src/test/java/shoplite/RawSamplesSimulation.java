package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;

/** Lecture 15.3: keep your own raw samples (one CSV line per request), because simulation.log is not for you. */
public class RawSamplesSimulation extends Simulation {

  // Where the samples go. Written once, after the run
  static final Path CSV = Path.of("target", "raw-samples.csv");

  // In memory during the run: adding to this queue never blocks a virtual user
  static final Queue<String> SAMPLES = new ConcurrentLinkedQueue<>();

  // Wraps a request: its first two checks save the response time and the status,
  // so they are saved even when a later check fails (a KO)
  static ChainBuilder sampled(String name, HttpRequestActionBuilder request) {
    return exec(request.check(responseTimeInMillis().saveAs("rt"), status().saveAs("status")))
        .exec(session -> {
          SAMPLES.add(System.currentTimeMillis() + "," + name + ","
              + session.getInt("status") + "," + (session.isFailed() ? "KO" : "OK") + ","
              + session.getInt("rt"));
          return session.markAsSucceeded().remove("rt").remove("status");
        });
  }

  ScenarioBuilder shopper = scenario("Shopper")
      .exec(sampled("Search products",
          http("Search products").get("/api/products").queryParam("q", "shoe")
              .check(jsonPath("$.content[0].id").saveAs("productId"))))
      .pause(1)
      .exec(sampled("Product details",
          http("Product details").get("/api/products/#{productId}")))
      .pause(1)
      .exec(session -> session.set("dealId", ThreadLocalRandom.current().nextInt(1, 751)))
      .exec(sampled("Open deal",
          http("Open deal").get("/api/products/#{dealId}").check(status().is(200))));

  {
    setUp(shopper.injectOpen(constantUsersPerSec(5).during(20))).protocols(Protocols.SHOPLITE);
  }

  @Override
  public void after() {
    List<String> lines = new ArrayList<>();
    lines.add("timestamp,request,status,result,responseTimeMs");
    lines.addAll(SAMPLES);
    try {
      Files.write(CSV, lines);
      System.out.println("Wrote " + SAMPLES.size() + " samples to " + CSV.toAbsolutePath());
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }
}
