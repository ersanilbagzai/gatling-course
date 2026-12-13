package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.*;

/**
 * Lecture 10.6 exercise: record and refactor a two-item web checkout.
 * 1. Convert har/two-item-checkout.har into recorded/TwoItemCheckoutRecording with the Recorder.
 * 2. Rebuild that journey here from WebShop and WebEndpoints: no request_N names, no recorded
 *    _csrf, productId, cartId or username, think time as ranges, a loop instead of a repeated block.
 * 3. Done when -Dusers=5 gives 0 KO, Search page 10, Cart page 5 (3 table rows), Place order 5.
 */
public class TwoItemCheckoutSimulation extends Simulation {

  // TODO: feeders, scenario, setUp
}
