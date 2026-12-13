package shoplite.enterprise;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.Protocols;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.ci.GateParams;

/** Lecture 17.2: the checkout journey, ready for Gatling Enterprise. It runs the same way on your laptop. */
public class EnterpriseCheckoutSimulation extends Simulation {

  // The same journey as the CI gate (16.1): log in, browse, then buy
  ScenarioBuilder shopper = scenario("Enterprise checkout")
      .exec(Auth.login)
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
    // On Gatling Enterprise, .gatling/package.conf sets them for the load generators
    setUp(shopper.injectOpen(constantUsersPerSec(GateParams.RATE).during(GateParams.DURATION)))
        .protocols(Protocols.SHOPLITE)
        .assertions(
            global().responseTime().percentile(95.0).lt(800),
            global().failedRequests().percent().lt(1.0),
            details("Buy", "Checkout").responseTime().percentile(95.0).lt(800));
  }
}
