package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import shoplite.chains.Cart;
import shoplite.chains.Checkout;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class TokenReuseSimulation extends Simulation {

  // Reads #{token}. Exactly one item: nobody else is shopping on my account right now
  HttpRequestActionBuilder myOwnCart = http("My cart")
      .get("/api/cart")
      .header("Authorization", "Bearer #{token}")
      .check(jsonPath("$.items[*]").count().is(1));

  // Reads #{token}. The same short journey for all three options: no login in it
  ChainBuilder shop =
      exec(session -> session.set("productId", 1))
          .exec(Cart.addProduct, myOwnCart, Checkout.placeOrder);

  // Option 1: tokens made BEFORE the run by scripts/make-tokens.sh, one line per user
  ScenarioBuilder fromFile = scenario("Token file")
      .feed(csv("target/tokens.csv"))
      .exec(shop);

  // Option 2: tokens made by our own Java code in before(): after the build, before the first user
  static final List<String> HOOK_TOKENS = new CopyOnWriteArrayList<>();
  static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
  static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:8080");

  @Override
  public void before() {
    HttpClient client = HttpClient.newHttpClient();
    for (int i = 201; i <= 202; i++) {
      HOOK_TOKENS.add(login(client, String.format("user%04d", i)));
    }
    System.out.println("before(): " + HOOK_TOKENS.size() + " tokens ready");
  }

  // Plain Java, not Gatling: blocking is fine here because no virtual user runs yet
  static String login(HttpClient client, String username) {
    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + "/api/auth/login"))
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(
              "{\"username\":\"" + username + "\",\"password\":\"" + Settings.PASSWORD + "\"}"))
          .build();
      String body = client.send(request, HttpResponse.BodyHandlers.ofString()).body();
      Matcher token = ACCESS_TOKEN.matcher(body);
      if (!token.find()) {
        throw new IllegalStateException("No token for " + username + ": " + body);
      }
      return token.group(1);
    } catch (Exception e) {
      throw new IllegalStateException("Login failed for " + username, e);
    }
  }

  ScenarioBuilder fromHook = scenario("Before hook")
      .exec(counter("hookNo").upTo(2))
      .exec(session -> session.set("token", HOOK_TOKENS.get(session.getInt("hookNo"))))
      .exec(shop);

  // Option 3: a login desk logs in 2 accounts DURING the run and puts the tokens on a shared queue.
  // Each shopper takes one (waits up to 10 s), shops, then puts it back for the next shopper
  static final SharedQueueBuilder TOKEN_POOL = sharedQueue("tokenPool");

  ScenarioBuilder loginDesk = scenario("Login desk")
      .exec(counter("deskNo").startingAt(301).upTo(303))
      .exec(session -> session.set("username", String.format("user%04d", session.getInt("deskNo"))))
      .exec(ApiEndpoints.login)
      .exitHereIfFailed()
      .exec(TOKEN_POOL.put("#{token}"));

  ScenarioBuilder poolShopper = scenario("Pool shopper")
      .exec(TOKEN_POOL.take("token").timeout(Duration.ofSeconds(10)))
      .exitHereIfFailed()
      .exec(shop)
      .exec(TOKEN_POOL.put("#{token}"));

  {
    setUp(
            fromFile.injectOpen(atOnceUsers(2)),
            fromHook.injectOpen(atOnceUsers(2)),
            loginDesk.injectOpen(atOnceUsers(2))
                .andThen(poolShopper.injectOpen(rampUsers(4).during(1))))
        .protocols(Protocols.SHOPLITE);
  }
}
