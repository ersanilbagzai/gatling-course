package shoplite.capstone;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import shoplite.chains.Checkout;
import shoplite.chains.WebShop;
import shoplite.endpoints.ApiEndpoints;
import shoplite.endpoints.WebEndpoints;

/** Capstone (lecture 19.3): the four journeys of the production log, built from the course's endpoints. */
public final class CapstoneJourneys {

  private CapstoneJourneys() {}

  // The lab's ceiling (lectures 19.3 and 19.4): never more than 27 shoppers inside at once on a laptop.
  // The model stays open (shoppers keep arriving), but when a new shopper would be the 28th inside,
  // the run stops: ShopLite is no longer keeping up, and the laptop must not go further.
  // The report is still written; CI also fails the job when it finds "LAB CEILING" in the log.
  // A shopper who leaves early (exitHereIfFailed) is never counted out, so the count errs high: safe
  static final int MAX_USERS_AT_ONCE = 27;
  static final AtomicInteger INSIDE = new AtomicInteger();

  static final ChainBuilder enter =
      exec(session -> session.set("inside", INSIDE.incrementAndGet()))
          .doIf(session -> session.getInt("inside") > MAX_USERS_AT_ONCE).then(
              exec(session -> {
                System.out.println("LAB CEILING: shopper " + session.getInt("inside")
                    + " would be inside at once (max " + MAX_USERS_AT_ONCE + "): ShopLite is not keeping up");
                return session;
              }).stopLoadGenerator("Lab ceiling reached: more than " + MAX_USERS_AT_ONCE + " shoppers at once"));

  static final ChainBuilder leave = exec(session -> {
    INSIDE.decrementAndGet();
    return session;
  });

  // Unique accounts: app buyers take user0001-user1000, web buyers user1001-user2000, each one once
  static Iterator<Map<String, Object>> accounts(int from, int to) {
    return IntStream.rangeClosed(from, to)
        .mapToObj(i -> Map.<String, Object>of("username", String.format("user%04d", i)))
        .iterator();
  }

  // The five search terms of the log, picked at random. The file has no header line: name the column
  static final FeederBuilder<String> TERMS = csv("data/search_terms.csv").headers("searchTerm").random();

  // One page of reading, 15 s in production, 0.5 s in the lab (Workload.TIME_SCALE)
  static final ChainBuilder think = pause(Workload.THINK_MIN, Workload.THINK_MAX);

  // The catalogue's first page, as the app's home screen shows it
  static final HttpRequestActionBuilder productList = http("Product list")
      .get("/api/products").queryParam("page", 0).queryParam("size", 20)
      .check(jsonPath("$.content[0].id").saveAs("productId"));

  // Reads #{searchTerm}. Saves productId (the first result)
  static final HttpRequestActionBuilder searchFor = http("Search products")
      .get("/api/products").queryParam("q", "#{searchTerm}")
      .check(jsonPath("$.content[0].id").saveAs("productId"));

  // Open any of the 500 products, then read it
  static final ChainBuilder randomProduct =
      exec(session -> session.set("productId", ThreadLocalRandom.current().nextInt(1, 501)))
          .exec(ApiEndpoints.product).exec(think);

  // Search, read the results, open the first result, read it
  static final ChainBuilder search =
      feed(TERMS).exec(searchFor).exec(think).exec(ApiEndpoints.product).exec(think);

  // Log: 1 list + 6 products = 7 requests
  public static final ScenarioBuilder BROWSE = scenario("Browse").exec(enter).group("Browse").on(
      exec(productList).exec(think).repeat(6).on(randomProduct)).exec(leave);

  // Log: 2 x (search + 3 products) = 8 requests
  public static final ScenarioBuilder SEARCH = scenario("Search").exec(enter).group("Search").on(
      repeat(2).on(search.exec(randomProduct, randomProduct))).exec(leave);

  // Log: login, search + 3 products, add, search + 2 products, add, checkout, order = 12 requests
  public static final ScenarioBuilder APP_BUY = scenario("App buy")
      .feed(accounts(1, 1000)).exec(enter)
      .group("App buy").on(
          exec(ApiEndpoints.login).exitHereIfFailed().exec(think)
              .exec(search, randomProduct, randomProduct)
              .exec(ApiEndpoints.addToCart).exec(think)
              .exec(search, randomProduct)
              .exec(ApiEndpoints.addToCart).exec(think)
              .exec(Checkout.placeOrder))
      .exec(leave);

  // Log: login page, login (+ redirect), search, add (+ redirect), search, search, add (+ redirect),
  // checkout page, place order = 12 requests. Gatling follows the 3 redirects itself
  public static final ScenarioBuilder WEB_BUY = scenario("Web buy")
      .feed(accounts(1001, 2000)).exec(enter)
      .group("Web buy").on(
          exec(WebShop.login).exitHereIfFailed().exec(think)
              .feed(TERMS).exec(WebEndpoints.searchFor).exec(think).exec(WebEndpoints.addToCart).exec(think)
              .feed(TERMS).exec(WebEndpoints.searchFor).exec(think)
              .feed(TERMS).exec(WebEndpoints.searchFor).exec(think).exec(WebEndpoints.addToCart).exec(think)
              .exec(WebShop.placeOrder))
      .exec(leave);
}
