package shoplite.capstone;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;

/**
 * Capstone (lecture 19.3): Black Friday readiness for ShopLite. One simulation, five profiles:
 *   -Dprofile=debug   one user per journey, no pauses (add -DhttpLog=DEBUG to see failing requests)
 *   -Dprofile=smoke   normal peak (1x) for 30 s: the pull-request gate
 *   -Dprofile=load    ramp to 5x in 10 s, hold 40 s: the Black Friday test
 *   -Dprofile=stress  5x, 5.5x, 6x, 12 s each: where does it bend? (no gate, read the report)
 *   -Dprofile=soak    5x for 55 s after a 5 s ramp: does anything drift? (a real soak runs for hours)
 * Every profile stops the run if more than 27 shoppers would be inside at once (CapstoneJourneys)
 */
public class BlackFridaySimulation extends Simulation {

  // The injection profile for one journey and its share of the traffic.
  // Open model: sessions keep arriving at this rate, however slow the shop gets
  static PopulationBuilder inject(ScenarioBuilder journey, double share) {
    double rate = Workload.rate(share);
    double oneX = Workload.POD_SESSIONS_PER_SEC * share;
    switch (Workload.PROFILE) {
      case "debug":
        return journey.injectOpen(atOnceUsers(1));
      case "smoke":
        return journey.injectOpen(constantUsersPerSec(rate).during(Workload.DURATION));
      case "load":
        return journey.injectOpen(
            rampUsersPerSec(0).to(rate).during(10), constantUsersPerSec(rate).during(Workload.DURATION));
      case "stress":
        return journey.injectOpen(
            incrementUsersPerSec(oneX / 2).times(3).eachLevelLasting(12).startingFrom(rate));
      case "soak":
        return journey.injectOpen(
            rampUsersPerSec(0).to(rate).during(5), constantUsersPerSec(rate).during(Workload.DURATION));
      default:
        throw new IllegalArgumentException("Unknown -Dprofile=" + Workload.PROFILE);
    }
  }

  {
    SetUp setUp = setUp(
            inject(CapstoneJourneys.BROWSE, Workload.BROWSE),
            inject(CapstoneJourneys.SEARCH, Workload.SEARCH),
            inject(CapstoneJourneys.APP_BUY, Workload.APP_BUY),
            inject(CapstoneJourneys.WEB_BUY, Workload.WEB_BUY))
        .protocols(Protocols.SHOPLITE);

    if (Workload.PROFILE.equals("debug")) {
      // Every journey once, as fast as possible: any error is a script bug
      setUp.disablePauses().assertions(global().failedRequests().count().is(0L));
    } else if (!Workload.PROFILE.equals("stress")) {
      // The brief's target: p95 < 1 s for EVERY request (forAll, so a slow login cannot hide
      // behind fast product pages), checkout p95 < 800 ms, errors < 1%
      setUp.assertions(
          forAll().responseTime().percentile(95.0).lt(1000),
          details("App buy", "Checkout").responseTime().percentile(95.0).lt(800),
          details("Web buy", "Place order").responseTime().percentile(95.0).lt(800),
          global().failedRequests().percent().lt(1.0));
    }
  }
}
