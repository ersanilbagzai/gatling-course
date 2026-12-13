package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.ApiEndpoints;

/** Reads: token, cartId. Writes: orderId. */
public final class Checkout {

  private Checkout() {}

  // Reads: token, orderId. Also reused by the web journey (lecture 6.6)
  public static final ChainBuilder verifyOrder = exec(ApiEndpoints.getOrder);

  // Place the order, then read it back
  public static final ChainBuilder placeOrder = exec(ApiEndpoints.checkout).exec(verifyOrder);
}
