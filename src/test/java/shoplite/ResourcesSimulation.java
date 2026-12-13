package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ResourcesSimulation extends Simulation {

  HttpProtocolBuilder protocol = Protocols.SHOPLITE.inferHtmlResources();

  ScenarioBuilder scn = scenario("Page resources")
      .exec(http("Login page").get("/shop/login"))
      .group("One by one").on(
          exec(http("Search shoe").get("/api/products").queryParam("q", "shoe")),
          exec(http("Search mug").get("/api/products").queryParam("q", "mug")),
          exec(http("Search shirt").get("/api/products").queryParam("q", "shirt")))
      .group("All at once").on(
          exec(httpConcurrentRequests(
              http("Search shoe").get("/api/products").queryParam("q", "shoe"),
              http("Search mug").get("/api/products").queryParam("q", "mug"),
              http("Search shirt").get("/api/products").queryParam("q", "shirt"))));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(protocol);
  }
}
