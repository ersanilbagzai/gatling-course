package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 12.2: clean up, seed the data, then the load, then clean up again. */
public class SetupTeardownSimulation extends Simulation {

  // -Drate=2 : shoppers arriving per second once the catalog is seeded (default 2)
  static final double RATE = Double.parseDouble(System.getProperty("rate", "2"));

  // -Dduration=20 : seconds of shopper arrivals (default 20)
  static final int DURATION = Integer.getInteger("duration", 20);

  // How many lamps the merchant lists before the shop opens
  static final int LAMPS = 5;

  static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:8080");

  // Plain Java, no Gatling: POST /api/admin/reset and return ShopLite's answer
  static String resetShopLite() {
    try {
      HttpRequest reset = HttpRequest.newBuilder(URI.create(BASE_URL + "/api/admin/reset"))
          .POST(HttpRequest.BodyPublishers.noBody())
          .build();
      return HttpClient.newHttpClient().send(reset, HttpResponse.BodyHandlers.ofString()).body();
    } catch (Exception e) {
      throw new IllegalStateException("ShopLite is not reachable at " + BASE_URL, e);
    }
  }

  // Runs once, after the simulation is built and before the first virtual user
  @Override
  public void before() {
    System.out.println("before(): " + resetShopLite());
  }

  // Runs once, after the last virtual user and before the HTML report
  @Override
  public void after() {
    System.out.println("after(): " + resetShopLite());
  }

  // Preparation: a merchant lists the lamps, one a second. Silent: not in the report
  ScenarioBuilder seed = scenario("Seed catalog")
      .exec(session -> session.set("username", "user1991"))
      .exec(ApiEndpoints.login.silent())
      .repeat(LAMPS, "lampNo").on(
          exec(http("Create product")
              .post("/api/products")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"name\":\"Lecture Lamp #{lampNo}\",\"category\":\"Lamps\","
                  + "\"price\":19.99,\"stock\":20}")).asJson()
              .check(status().is(201))
              .silent())
              .pause(1));

  // The shop must show every seeded lamp. Saves productId (the first lamp)
  HttpRequestActionBuilder findLamps = http("Find lamps")
      .get("/api/products").queryParam("q", "Lecture Lamp")
      .check(
          jsonPath("$.totalElements").ofInt().is(LAMPS),
          jsonPath("$.content[0].id").saveAs("productId"));

  // The load we measure: log in, find a lamp, buy it
  ScenarioBuilder shopper = scenario("Shopper")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(findLamps)
      .exitHereIfFailed()
      .exec(Cart.addProduct, Checkout.placeOrder);

  {
    setUp(
        seed.injectOpen(atOnceUsers(1))
            .andThen(shopper.injectOpen(constantUsersPerSec(RATE).during(DURATION))))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
