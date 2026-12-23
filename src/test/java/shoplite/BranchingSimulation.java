package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class BranchingSimulation extends Simulation {

  // A search whose request name says which branch sent it, so the report counts the branches
  static ChainBuilder searchFor(String branch, String term) {
    return exec(http(branch + ": " + term).get("/api/products").queryParam("q", term));
  }

  // Each user opens the product with its own id: 1 Shirts, 2 Bags, 3 Watches, 4 Books, 5 Shoes, 6 Shirts...
  ChainBuilder openOwnProduct =
      exec(session -> session.set("productId", session.userId()))
          .exec(ApiEndpoints.product);

  ScenarioBuilder shopper = scenario("Branching shopper")
      .exec(openOwnProduct)
      // doIf: only book readers look for more books
      .doIf(session -> session.getString("category").equals("Books")).then(
          searchFor("More books", "book"))
      // doIfOrElse: cheap enough? log in and add it to the cart. Too dear? keep searching
      .doIfOrElse(session -> session.getDouble("price") < 100.0).then(
          Auth.login, Cart.addProduct)
      .orElse(
          searchFor("Too dear", Settings.SEARCH_TERM))
      // doSwitch: cross-sell by category. Shirts and Books have no case, so they skip it
      .doSwitch("#{category}").on(
          onCase("Shoes").then(searchFor("Cross-sell", "bag")),
          onCase("Bags").then(searchFor("Cross-sell", "watch")),
          onCase("Watches").then(searchFor("Cross-sell", "shirt")))
      // randomSwitch: what the shopper searches next. A dice roll per user, so about 60/30/10
      .randomSwitch().on(
          percent(60.0).then(searchFor("Mix", "shoe")),
          percent(30.0).then(searchFor("Mix", "bag")),
          percent(10.0).then(searchFor("Mix", "watch")))
      // roundRobinSwitch: users take turns, A, B, A, B: an exact half-and-half split
      .roundRobinSwitch().on(
          searchFor("Banner A", "canvas"),
          searchFor("Banner B", "travel"));

  {
    setUp(shopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
