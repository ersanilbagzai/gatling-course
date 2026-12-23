package shoplite.recorded;

import java.time.Duration;
import java.util.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class WebCheckoutRecording extends Simulation {

  private HttpProtocolBuilder httpProtocol = http
    .baseUrl("http://localhost:8080")
    .inferHtmlResources(AllowList(), DenyList(".*\\.css", ".*\\.js", ".*\\.png", ".*\\.ico", ".*\\.woff2?"))
    .acceptHeader("text/html")
    .acceptLanguageHeader("en-GB,en;q=0.9")
    .userAgentHeader("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36");
  
  private Map<CharSequence, String> headers_1 = Map.of("Origin", "http://localhost:8080");


  private ScenarioBuilder scn = scenario("WebCheckoutRecording")
    .exec(
      http("request_0")
        .get("/shop/login"),
      pause(3),
      http("request_1")
        .post("/shop/login")
        .headers(headers_1)
        .formParam("_csrf", "ANhm7JsZWoeVSQZ5zGZbPvfMuWm4N28zyCbfLM8ubtjlN7blNOgEjf18P-S4K2Aa_ktvCsT4lFHeB1oe_BHoSq1PXuiBVYPW")
        .formParam("username", "user0001")
        .formParam("password", "shoplite"),
      pause(2),
      http("request_2")
        .get("/shop/products?q=shoe"),
      pause(4),
      http("request_3")
        .post("/shop/cart/add")
        .headers(headers_1)
        .formParam("_csrf", "NvLaiBgIhsilECxW8F-Ulz4X0VV0jyBJb8_i5p6OhiEnYtYKU5fq7Hw-sqqIdh9hlXKgpw0u_DcVvBJkXKqH0f26tRhBUOY4")
        .formParam("productId", "5"),
      pause(2),
      http("request_4")
        .get("/shop/checkout"),
      pause(5),
      http("request_5")
        .post("/shop/checkout")
        .headers(headers_1)
        .formParam("_csrf", "Nh2JyHae70RqrKKcZ92fYZpS50GPLE8N6tjBR2SB5HwdMoKdU3i5rBKo2yZHypGrAvCrUalryiPuH30g2b2kcAe110V7ALKv")
        .formParam("cartId", "69654389-cfaa-413b-b22b-c0c3aa51c48d")
        .formParam("fullName", "Test Shopper")
        .formParam("address", "1 Test Street")
    );

  {
	  setUp(scn.injectOpen(atOnceUsers(1))).protocols(httpProtocol);
  }
}
