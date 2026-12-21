package shoplite;

import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.http.*;

public final class Protocols {

  // One HTTP protocol, shared by every ShopLite simulation
  public static final HttpProtocolBuilder SHOPLITE = http
      .baseUrl(System.getProperty("baseUrl", "http://localhost:8080"))
      .acceptHeader("application/json")
      .userAgentHeader("ShopLite-Gatling-Course");
}
