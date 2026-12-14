package shoplite.chains

import io.gatling.javaapi.core.ChainBuilder
import io.gatling.javaapi.core.CoreDsl.exec
import shoplite.endpoints.ApiEndpoints

/** Reads: token, productId. Writes: cartId. */
object Cart {

    // Add one of the chosen product, then look at the cart for a second
    val addProduct: ChainBuilder = exec(ApiEndpoints.addToCart).pause(1)
}
