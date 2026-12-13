package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ArraysSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Arrays and filters")
      .exec(http("Search shirts").get("/api/products")
          .queryParam("q", "Shirt").queryParam("size", "5")
          .check(
              jsonPath("$.content[*].id").count().is(5),
              jsonPath("$.content[*].id").findAll().saveAs("allIds"),
              jsonPath("$.content[*].id").findRandom().saveAs("randomId"),
              jsonPath("$.content[?(@.name == 'Linen Shirt 16')].id").saveAs("linenId"),
              jsonPath("$.content[?(@.price < 50)].id").findAll().saveAs("cheapIds"),
              jmesPath("content[?price < `50`].id").ofList().saveAs("cheapIdsJmes")))
      .exec(session -> {
        System.out.println("allIds = " + session.get("allIds"));
        System.out.println("randomId = " + session.get("randomId"));
        System.out.println("linenId = " + session.get("linenId"));
        System.out.println("cheapIds = " + session.get("cheapIds"));
        System.out.println("cheapIdsJmes = " + session.get("cheapIdsJmes"));
        return session;
      })
      .exec(http("Random product").get("/api/products/#{randomId}")
          .check(jsonPath("$.id").isEL("#{randomId}")))
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
