package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class FailureHandlingSimulation extends Simulation {

  ScenarioBuilder shopper = scenario("Careful shopper")
      // 1. Login fails = the test setup is wrong: crash the whole run, the build fails
      .exec(Auth.login)
      .crashLoadGeneratorIf("Login failed for #{username}: check -Dpassword", session -> session.isFailed())
      // 2. The flaky step: up to 3 tries, waiting 1 s before each retry
      .tryMax(3, "attempt").on(
          doIf(session -> session.getInt("attempt") > 0).then(pause(1)),
          Catalog.openDeal)
      // 3. A rule no check can see: our shoppers never pay more than 150
      .exec(session -> session.getDouble("price") > 150.0 ? session.markAsFailed() : session)
      // 4. Out of tries, or over budget: this user leaves here
      .exitHereIfFailed()
      // 5. Buying is one block: if a step fails, skip the rest of it, but keep the user
      .exitBlockOnFail().on(
          Cart.addProduct,
          Checkout.placeOrder)
      .exec(ApiEndpoints.search);

  {
    setUp(shopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
