package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/** Lecture 12.3: no HTTP at all. 20 users each count 10,000 times into shared Java fields. */
public class ThreadSafetySimulation extends Simulation {

  static final int USERS = 20;
  static final int TIMES = 10_000;

  // Shared by every virtual user: thread-safe types, so no update is ever lost
  static final AtomicInteger TALLY = new AtomicInteger();
  static final Queue<Long> TICKETS = new ConcurrentLinkedQueue<>();

  ScenarioBuilder counter = scenario("Tally")
      .repeat(TIMES).on(
          exec(session -> {
            TALLY.incrementAndGet();
            TICKETS.add(session.userId());
            return session;
          }));

  @Override
  public void after() {
    System.out.println("after(): expected " + USERS * TIMES + ", tally " + TALLY.get()
        + ", tickets " + TICKETS.size());
  }

  {
    setUp(counter.injectOpen(atOnceUsers(USERS)));
  }
}
