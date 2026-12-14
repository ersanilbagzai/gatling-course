package shoplite.chains

import io.gatling.javaapi.core.ChainBuilder
import io.gatling.javaapi.core.CoreDsl.exec
import shoplite.endpoints.ApiEndpoints

/** Writes: productId, productName. */
object Catalog {

    // Search, read the results for 1 to 2 seconds, open the first product
    val browse: ChainBuilder = exec(ApiEndpoints.search).pause(1, 2).exec(ApiEndpoints.product)
}
