package shoplite.enterprise;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.ci.GateParams;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 17.2: the checkout journey, ready for Gatling Enterprise. It runs the same way on your laptop. */
public class EnterpriseCheckoutSimulation extends Simulation {

  // Lecture 17.3: one ShopLite account per virtual user across ALL load generators.
  // session.userId() starts again at 1 on every load generator, so two generators would share user0001.
  // A counter with shard() gives each load generator its own slice of 1..2000 (no effect outside Gatling Enterprise)
  ChainBuilder login =
      exec(counter("accountNumber").startingAt(1).upTo(2001).shard())
          .exec(session -> session.set("username", String.format("user%04d", session.getInt("accountNumber"))))
          .exec(ApiEndpoints.login);

  // The same journey as the CI gate (16.1): log in, browse, then buy
  ScenarioBuilder shopper = scenario("Enterprise checkout")
      .exec(login)
      .exitHereIfFailed()
      .group("Browse").on(Catalog.browse)
      .group("Buy").on(Cart.addProduct, Checkout.placeOrder);

  @Override
  public void before() {
    // deploymentInfo tells a load generator where it runs. Outside Gatling Enterprise it is a no-op:
    // run id and location are null, this is generator 1 of 1
    System.out.printf("Run %s, location %s, load generator %d of %d%n",
        deploymentInfo.runId,
        deploymentInfo.locationName,
        deploymentInfo.indexOfLoadGeneratorInRun + 1,
        deploymentInfo.numberOfLoadGeneratorsInRun);
  }

  {
    // Load and target come from the environment (16.2): GATE_RATE, GATE_DURATION, SHOPLITE_URL.
    // On Gatling Enterprise, .gatling/package.conf sets them for the load generators.
    // Lecture 17.3: with several load generators, Gatling Enterprise splits this profile between them
    setUp(shopper.injectOpen(constantUsersPerSec(GateParams.RATE).during(GateParams.DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(
            global().responseTime().percentile(95.0).lt(800),
            global().failedRequests().percent().lt(1.0),
            details("Buy", "Checkout").responseTime().percentile(95.0).lt(800));
  }
}
