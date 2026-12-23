package shoplite.recorded;

import java.time.Duration;
import java.util.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class TwoItemCheckoutRecording extends Simulation {

  private HttpProtocolBuilder httpProtocol = http
    .baseUrl("http://localhost:8080")
    .inferHtmlResources(AllowList(), DenyList(".*\\.css", ".*\\.js", ".*\\.png", ".*\\.ico", ".*\\.woff2?"))
    .acceptHeader("text/html")
    .acceptLanguageHeader("en-GB,en;q=0.9")
    .userAgentHeader("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36");
  
  private Map<CharSequence, String> headers_1 = Map.of("Origin", "http://localhost:8080");


  private ScenarioBuilder scn = scenario("TwoItemCheckoutRecording")
    .exec(
      http("request_0")
        .get("/shop/login"),
      pause(3),
      http("request_1")
        .post("/shop/login")
        .headers(headers_1)
        .formParam("_csrf", "xS4a0gS1I8M8FQJxcV7Fg9wyU7iqTAuOwQWlMhftab_T4TZo9BgvsTDWE_YRdGRFE3Pxsu1UftrMfzKjojecBSHZXNy20FMN")
        .formParam("username", "user0002")
        .formParam("password", "shoplite"),
      pause(2),
      http("request_2")
        .get("/shop/products?q=bag"),
      pause(4),
      http("request_3")
        .post("/shop/cart/add")
        .headers(headers_1)
        .formParam("_csrf", "PNxIPzxnBTCR8BYEI2GGkxUyQ68kExc7-p7K9qW62ouN04WbCepxCg5TPFa8xi5lGkyy8iULbs5AcCMWw62pl5fb77PstbCv")
        .formParam("productId", "2"),
      pause(2),
      http("request_4")
        .get("/shop/products?q=shirt"),
      pause(4),
      http("request_5")
        .post("/shop/cart/add")
        .headers(headers_1)
        .formParam("_csrf", "bakvF3ZC-aYvEWb7ZLwtgaG4nSnQPK6HFV_JBUmYPJsvOPaIWJ8WIkR2wMACJ16aXZEZ4JGBsEi0X5qqLGyqZHv5CaNOXsO8")
        .formParam("productId", "1"),
      pause(2),
      http("request_6")
        .get("/shop/checkout"),
      pause(5),
      http("request_7")
        .post("/shop/checkout")
        .headers(headers_1)
        .formParam("_csrf", "e62wugtZKbYOc5clROnCginugBN6LA_Lu-x-x583M015TVgUTpuJjzltENAjRa9EfcT24xnXrXIeTzvmgt8dpq1WBnUYK20g")
        .formParam("cartId", "ad159d08-b43f-4892-a1ae-53444ad93305")
        .formParam("fullName", "Test Shopper")
        .formParam("address", "1 Test Street")
    );

  {
	  setUp(scn.injectOpen(atOnceUsers(1))).protocols(httpProtocol);
  }
}
