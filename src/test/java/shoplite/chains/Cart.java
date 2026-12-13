package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.ApiEndpoints;

/** Reads: token, productId. Writes: cartId. */
public final class Cart {

  private Cart() {}

  // Add one of the chosen product, then look at the cart for a second
  public static final ChainBuilder addProduct = exec(ApiEndpoints.addToCart).pause(1);
}
