package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.ApiEndpoints;

/** Writes: productId. */
public final class Catalog {

  // Search, wait one second, open the first product
  public static final ChainBuilder browse =
      exec(ApiEndpoints.search).pause(1).exec(ApiEndpoints.product);
}
