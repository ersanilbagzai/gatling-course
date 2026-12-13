package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import java.util.concurrent.ThreadLocalRandom;
import shoplite.endpoints.ApiEndpoints;

/** Writes: productId, productName, category, price. */
public final class Catalog {

  private Catalog() {}

  // Search, read the results for 1 to 2 seconds, open the first product
  public static final ChainBuilder browse =
      exec(ApiEndpoints.search).pause(1, 2).exec(ApiEndpoints.product);

  // Our flaky step. A "deal of the day" link points at a random id from 1 to 750.
  // ShopLite has 500 products, so about 1 click in 3 is a real 404 (an expired deal)
  public static final ChainBuilder openDeal =
      exec(session -> session.set("productId", ThreadLocalRandom.current().nextInt(1, 751)))
          .exec(ApiEndpoints.deal);
}
