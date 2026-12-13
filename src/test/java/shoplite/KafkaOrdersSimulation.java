package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.kafka.KafkaDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.kafka.*;
import java.time.Duration;
import shoplite.kafka.ShippingService;

/** Lecture 13.6: send an order to Kafka and measure until the shipping event comes back. */
public class KafkaOrdersSimulation extends Simulation {

  // -Dusers=5 : users, one a second (default 5). Community Edition stops a Kafka test at the 6th user
  static final int USERS = Integer.getInteger("users", 5);

  static final String BOOTSTRAP = System.getProperty("kafka", "localhost:9092");

  KafkaProtocolBuilder kafkaProtocol = kafka
      .bootstrapServers(BOOTSTRAP)
      // like the producers of the system under test
      .producerProperty("linger.ms", "0")
      .replyTimeout(Duration.ofSeconds(10));

  ScenarioBuilder scn = scenario("Order pipeline")
      .exec(session -> session.set("orderId", "order-" + session.userId()))
      .exec(
          kafka("Place order")
              .send("orders")
              .value(StringBody("{\"orderId\":\"#{orderId}\"}"))
              .key("#{orderId}")
              // tracked BEFORE the record is sent, so the event can't come first
              .subscribe(
                  kafka("Order shipped")
                      .subscribe("order-events")
                      .correlationId("#{orderId}")
                      .check(jsonPath("$.status").is("SHIPPED"))),
          // waits for this user's subscriptions
          kafka.poll());

  // The shipping stand-in runs while the test runs
  private ShippingService shipping;

  @Override
  public void before() {
    shipping = ShippingService.start(BOOTSTRAP);
  }

  @Override
  public void after() {
    try {
      shipping.stop();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  {
    setUp(scn.injectOpen(rampUsers(USERS).during(USERS)))
        .protocols(kafkaProtocol)
        .assertions(global().failedRequests().count().is(0L));
  }
}
