package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.WebEndpoints;

/** What a shopper does on the HTML pages. */
public final class WebShop {

  // Reads: username. Writes: csrf
  public static final ChainBuilder login = exec(WebEndpoints.loginPage, WebEndpoints.formLogin);

  // Reads: cartId. Writes: csrf, orderId
  public static final ChainBuilder placeOrder =
      exec(WebEndpoints.checkoutForm).pause(1).exec(WebEndpoints.placeOrder);
}
