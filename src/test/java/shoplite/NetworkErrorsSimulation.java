package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.time.Duration;

/** Lecture 14.2: three network failures, reproduced through NGINX (troubleshooting/nginx). */
public class NetworkErrorsSimulation extends Simulation {

  // -DproxyUrl=http://localhost:8088 : the NGINX in front of ShopLite (default http://localhost:8088)
  static final String PROXY_URL = System.getProperty("proxyUrl", "http://localhost:8088");

  // -DtlsUrl=https://localhost:8447 : a port that accepts TCP but never answers TLS (default https://localhost:8447)
  static final String TLS_URL = System.getProperty("tlsUrl", "https://localhost:8447");

  // -Dusers=1 : how many users walk through the three faults (default 1)
  static final int USERS = Integer.getInteger("users", 1);

  HttpProtocolBuilder viaNginx = http
      .baseUrl(PROXY_URL)
      .acceptHeader("application/json")
      .userAgentHeader("ShopLite-Gatling-Course");

  ScenarioBuilder throughNginx = scenario("Through NGINX")
      // Control: the same product through the healthy path
      .exec(http("Healthy").get("/api/products/1"))
      // Fault 1: the proxy closes the connection without answering
      .exec(http("Hang-up").get("/fault/hangup/api/products/1"))
      // Fault 2: the proxy drips the page; we give up after 2 seconds
      .exec(http("Slow")
          .get("/fault/slow/api/products?size=100")
          .requestTimeout(Duration.ofSeconds(2)))
      // Fault 3: TCP connects, but the TLS handshake never gets an answer
      .exec(http("TLS handshake").get(TLS_URL + "/api/products/1"));

  {
    setUp(throughNginx.injectOpen(atOnceUsers(USERS))).protocols(viaNginx);
  }
}
