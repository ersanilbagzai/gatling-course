package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

/** Lecture 14.4: one connection pool per user (browsers) vs one shared pool (server to server). */
public class ConnectionsSimulation extends Simulation {

  // -Dshare=true : all virtual users share ONE connection pool (default false: one pool per user)
  static final boolean SHARE = Boolean.getBoolean("share");

  // -DmaxConn=2 : parallel connections per host per user for resources over HTTP/1.1 (default 6)
  static final int MAX_CONN = Integer.getInteger("maxConn", 6);

  // -Drate=5 : users arriving per second, for 10 seconds (default 5)
  static final double RATE = Double.parseDouble(System.getProperty("rate", "5"));

  // A browser-like pool per user, or one pool for everybody
  HttpProtocolBuilder perUser = Protocols.SHOPLITE.maxConnectionsPerHost(MAX_CONN);
  HttpProtocolBuilder protocol = SHARE ? perUser.shareConnections() : perUser;

  // A product page that loads 6 related products in parallel, like a browser loads images
  ScenarioBuilder browse = scenario("Browse")
      .exec(http("Product page").get("/api/products/1")
          .resources(
              http("Related 2").get("/api/products/2"),
              http("Related 3").get("/api/products/3"),
              http("Related 4").get("/api/products/4"),
              http("Related 5").get("/api/products/5"),
              http("Related 6").get("/api/products/6"),
              http("Related 7").get("/api/products/7")))
      .pause(1)
      .exec(http("Next product").get("/api/products/8"));

  {
    setUp(browse.injectOpen(constantUsersPerSec(RATE).during(10))).protocols(protocol);
  }
}
