package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.WebEndpoints;

/** The web shop journey in three business actions. */
public final class WebShop {

  private WebShop() {}

  // Reads: username. Writes: csrf
  public static final ChainBuilder login = exec(WebEndpoints.loginPage, WebEndpoints.formLogin);

  // Reads: csrf. Writes: productId, csrf
  public static final ChainBuilder addFirstResult =
      exec(WebEndpoints.searchPage).pause(1, 2).exec(WebEndpoints.addToCart);

  // Reads: searchTerm, csrf. Writes: productId, csrf (lecture 10.4)
  public static final ChainBuilder addResultFor =
      exec(WebEndpoints.searchFor).pause(1, 2).exec(WebEndpoints.addToCart);

  // Reads: csrf. Writes: cartId, csrf, orderId
  public static final ChainBuilder placeOrder =
      exec(WebEndpoints.checkoutPage, WebEndpoints.placeOrder);
}
