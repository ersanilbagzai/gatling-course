package shoplite.kafka;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

/**
 * Lecture 13.6: a stand-in for the shipping service. It reads every record on the "orders" topic
 * and writes {"orderId":...,"status":"SHIPPED"} on "order-events", with the same key, 200 ms later.
 */
public final class ShippingService implements Runnable {

  private final String bootstrap;
  private final AtomicBoolean running = new AtomicBoolean(true);
  private final long startedAt = System.currentTimeMillis();
  private final Thread thread = new Thread(this, "shipping-service");

  private ShippingService(String bootstrap) {
    this.bootstrap = bootstrap;
  }

  public static ShippingService start(String bootstrap) {
    ShippingService service = new ShippingService(bootstrap);
    service.thread.start();
    return service;
  }

  public void stop() throws InterruptedException {
    running.set(false);
    thread.join(5000);
  }

  @Override
  public void run() {
    Properties c = new Properties();
    c.put("bootstrap.servers", bootstrap);
    // a new group each run, reading from the beginning: no order is missed while the group starts
    c.put("group.id", "shipping-service-" + startedAt);
    c.put("auto.offset.reset", "earliest");
    c.put("key.deserializer", StringDeserializer.class.getName());
    c.put("value.deserializer", StringDeserializer.class.getName());
    Properties p = new Properties();
    p.put("bootstrap.servers", bootstrap);
    p.put("linger.ms", "0");
    p.put("key.serializer", StringSerializer.class.getName());
    p.put("value.serializer", StringSerializer.class.getName());
    try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(c);
        KafkaProducer<String, String> producer = new KafkaProducer<>(p)) {
      consumer.subscribe(List.of("orders"));
      while (running.get()) {
        for (ConsumerRecord<String, String> order : consumer.poll(Duration.ofMillis(100))) {
          if (order.timestamp() < startedAt) {
            continue; // an order from an earlier run
          }
          sleep(200); // packing the parcel
          producer.send(new ProducerRecord<>("order-events", order.key(),
              "{\"orderId\":\"" + order.key() + "\",\"status\":\"SHIPPED\"}"));
        }
      }
    }
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
