package shoplite.chains

import io.gatling.javaapi.core.ChainBuilder
import io.gatling.javaapi.core.CoreDsl.exec
import shoplite.endpoints.ApiEndpoints

/** Reads: token, cartId. Writes: orderId. */
object Checkout {

    // Reads: token, orderId
    val verifyOrder: ChainBuilder = exec(ApiEndpoints.getOrder)

    // Place the order, then read it back
    val placeOrder: ChainBuilder = exec(ApiEndpoints.checkout).exec(verifyOrder)
}
