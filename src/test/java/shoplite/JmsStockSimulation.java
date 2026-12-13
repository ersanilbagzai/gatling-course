package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.jms.JmsDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.jms.*;
import jakarta.jms.Connection;
import java.time.Duration;
import shoplite.jms.WarehouseResponder;

/** Lecture 13.6: JMS fire-and-forget and request-reply, against a local ActiveMQ broker. */
public class JmsStockSimulation extends Simulation {

  // -Drate=2 : users arriving per second (default 2)
  static final double RATE = Double.parseDouble(System.getProperty("rate", "2"));

  // -Dduration=10 : seconds of arrivals (default 10)
  static final int DURATION = Integer.getInteger("duration", 10);

  // -DjmsUrl=... : the broker (default: ActiveMQ from docker-compose.yml).
  // Without Docker: -DjmsUrl="vm://shoplite?broker.persistent=false" starts one inside this JVM
  static final String BROKER_URL = System.getProperty("jmsUrl", "tcp://localhost:61616");

  // Gatling looks the ConnectionFactory up by its JNDI name
  JmsJndiConnectionFactoryBuilder connectionFactory = jmsJndiConnectionFactory
      .connectionFactoryName("ConnectionFactory")
      .url(BROKER_URL)
      .contextFactory(WarehouseResponder.CONTEXT_FACTORY);

  JmsProtocolBuilder jmsProtocol = jms
      .connectionFactory(connectionFactory)
      .matchByCorrelationId()
      .replyTimeout(Duration.ofSeconds(3));

  ScenarioBuilder scn = scenario("Warehouse messages")
      .exec(
          // fire and forget: done when the broker has the message
          jms("Order placed").send()
              .queue("orders.placed")
              .textMessage(session -> "{\"orderId\":\"order-" + session.userId() + "\"}"),
          // request-reply: done when the reply comes back
          jms("Reserve stock").requestReply()
              .queue("stock.reserve")
              .textMessage("{\"productId\":7,\"quantity\":1}")
              .check(jsonPath("$.status").is("RESERVED")));

  // The warehouse stand-in answers on stock.reserve while the test runs
  private Connection warehouse;

  @Override
  public void before() {
    warehouse = WarehouseResponder.start(BROKER_URL);
  }

  @Override
  public void after() {
    WarehouseResponder.stop(warehouse);
  }

  {
    setUp(scn.injectOpen(constantUsersPerSec(RATE).during(DURATION)))
        .protocols(jmsProtocol)
        .assertions(global().failedRequests().count().is(0L));
  }
}
