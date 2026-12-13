package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import java.util.Map;

public class ElSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Gatling EL")
      .exec(session -> session
          .set("term", "shoe")
          .set("username", "user0001")
          .set("basket", Map.of("productId", 10, "quantity", 2)))
      // A list and a map from one response
      .exec(http("Search").get("/api/products").queryParam("q", "#{term}").queryParam("size", "5")
          .check(
              jsonPath("$.content[*].id").ofInt().findAll().saveAs("ids"),
              jsonPath("$.content[0]").ofMap().saveAs("first")))
      // Index access: first, last, random
      .exec(http("First product").get("/api/products/#{ids(0)}")
          .check(jsonPath("$.name").isEL("#{first.name}")))
      .exec(http("Last product").get("/api/products/#{ids(-1)}"))
      .exec(http("Random product").get("/api/products/#{ids.random()}"))
      // Key access into a map
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Add to cart").post("/api/cart/items")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody("#{basket.jsonStringify()}")).asJson()
          .check(jsonPath("$.items[0].productId").isEL("#{basket.productId}")));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
