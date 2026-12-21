package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.ApiEndpoints;

/** Reads: token, cartId. Writes: orderId. */
public final class Checkout {

  // Reads: token, orderId. Other journeys can use it too
  public static final ChainBuilder verifyOrder = exec(ApiEndpoints.getOrder);

  // Place the order, then read it back
  public static final ChainBuilder placeOrder = exec(ApiEndpoints.checkout).exec(verifyOrder);
}
