package shoplite;

import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.http.*;

public final class Protocols {

  // One HTTP protocol, shared by every ShopLite simulation.
  // Lecture 16.2: -DbaseUrl wins, then the SHOPLITE_URL environment variable (CI), then localhost:8080
  public static final HttpProtocolBuilder SHOPLITE = http
      .baseUrl(System.getProperty("baseUrl",
          System.getenv().getOrDefault("SHOPLITE_URL", "http://localhost:8080")))
      .acceptHeader("application/json")
      .userAgentHeader("ShopLite-Gatling-Course");
}
