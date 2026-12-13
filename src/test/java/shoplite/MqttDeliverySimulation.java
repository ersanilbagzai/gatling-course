package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.mqtt.MqttDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.mqtt.*;
import java.time.Duration;

/** Lecture 13.6: delivery vans report their position over MQTT and wait for the broker to deliver it. */
public class MqttDeliverySimulation extends Simulation {

  // -Dusers=5 : vans, one a second (default 5). Community Edition stops an MQTT test at the 6th user
  static final int USERS = Integer.getInteger("users", 5);

  MqttProtocolBuilder mqttProtocol = mqtt
      .broker("localhost", 1883)
      // a message answers a publish when both carry the same vanId
      .correlateBy(jsonPath("$.vanId"));

  ScenarioBuilder scn = scenario("Delivery van")
      .exec(session -> session.set("vanId", "van-" + session.userId()))
      .exec(
          mqtt("Connect").connect(),
          mqtt("Subscribe").subscribe("vans/#{vanId}/position"),
          // publish, then block until the broker delivers the message back to us
          mqtt("Report position")
              .publish("vans/#{vanId}/position")
              .message(StringBody("{\"vanId\":\"#{vanId}\",\"lat\":52.52,\"lon\":13.40}"))
              .await(Duration.ofSeconds(2))
              .check(jsonPath("$.lat").ofDouble().is(52.52)));

  {
    setUp(scn.injectOpen(rampUsers(USERS).during(USERS)))
        .protocols(mqttProtocol)
        .assertions(global().failedRequests().count().is(0L));
  }
}
