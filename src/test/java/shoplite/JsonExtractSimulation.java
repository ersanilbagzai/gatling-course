package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class JsonExtractSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Extract JSON")
      .exec(http("Search shirts").get("/api/products")
          .queryParam("q", "Shirt").queryParam("size", "5")
          .check(
              jsonPath("$.totalElements").ofInt().gt(0),
              jsonPath("$.content[0].id").saveAs("productId"),
              jmesPath("content[0].name").saveAs("productName")))
      .exec(session -> {
        System.out.println("productId = " + session.getString("productId"));
        System.out.println("productName = " + session.getString("productName"));
        return session;
      })
      .exec(http("Get product").get("/api/products/#{productId}")
          .check(jmesPath("name").isEL("#{productName}")))
      ;

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
