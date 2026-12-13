package shoplite.suite;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ScenarioBuilder;
import shoplite.chains.Auth;
import shoplite.chains.Cart;
import shoplite.chains.Catalog;
import shoplite.chains.Checkout;

/** Lecture 12.4: the journeys live here, so any simulation can combine them. */
public final class Journeys {

  private Journeys() {}

  // Search and open a product: no account needed
  public static final ScenarioBuilder CATALOG = scenario("Catalog")
      .exec(Catalog.browse);

  // Log in, find a product, buy it
  public static final ScenarioBuilder CHECKOUT = scenario("Checkout journey")
      .exec(Auth.login)
      .exitHereIfFailed()
      .exec(Catalog.browse, Cart.addProduct, Checkout.placeOrder);
}
