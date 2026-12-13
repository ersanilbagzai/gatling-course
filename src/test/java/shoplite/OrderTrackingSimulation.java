package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 13.3: follow an order's status over Server-Sent Events. */
public class OrderTrackingSimulation extends Simulation {

  // -DtrackRate=1 : shoppers arriving per second (default 1)
  static final double TRACK_RATE = Double.parseDouble(System.getProperty("trackRate", "1"));

  // -Dduration=20 : seconds of arrivals (default 20)
  static final int DURATION = Integer.getInteger("duration", 20);

  // One check per status event. ShopLite sends: event "status", data {"orderId":"...","status":"..."}
  static SseMessageCheck status(String expected) {
    return sse.checkMessage(expected)
        .check(
            jmesPath("event").is("status"),
            jmesPath("data.status").is(expected),
            jmesPath("data.orderId").isEL("#{orderId}"));
  }

  ScenarioBuilder tracker = scenario("Order tracker")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse, Cart.addProduct, exec(ApiEndpoints.checkout))
      .exec(
          // Open the stream with a POST and a JSON body. The first event, PLACED, comes at once
          sse("Track order")
              .post("/api/orders/#{orderId}/events")
              .header("Authorization", "Bearer #{token}")
              .body(StringBody("{\"orderId\":\"#{orderId}\"}")).asJson()
              .await(5).on(status("PLACED")),
          // The server pushes the next two at its own pace, about 1 s apart
          sse("Wait for shipping").setCheck()
              .await(5).on(status("PAID"), status("SHIPPED")),
          sse("Stop tracking").close());

  {
    setUp(tracker.injectOpen(constantUsersPerSec(TRACK_RATE).during(DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(global().failedRequests().count().is(0L));
  }
}
