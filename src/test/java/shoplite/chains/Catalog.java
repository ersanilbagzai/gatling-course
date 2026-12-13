package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.ApiEndpoints;

/** Writes: productId, productName. */
public final class Catalog {

  private Catalog() {}

  // Search, read the results for 1 to 2 seconds, open the first product
  public static final ChainBuilder browse =
      exec(ApiEndpoints.search).pause(1, 2).exec(ApiEndpoints.product);
}
