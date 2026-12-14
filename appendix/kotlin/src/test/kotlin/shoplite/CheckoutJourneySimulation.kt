package shoplite

import io.gatling.javaapi.core.CoreDsl.*
import io.gatling.javaapi.core.ScenarioBuilder
import io.gatling.javaapi.core.Simulation
import shoplite.chains.Auth
import shoplite.chains.Cart
import shoplite.chains.Catalog
import shoplite.chains.Checkout
import shoplite.config.Settings

// Appendix A.2: lecture 6.4's CheckoutJourneySimulation in Kotlin
class CheckoutJourneySimulation : Simulation() {

    // One scenario = one virtual user's journey. All four chains share its session
    private val journey: ScenarioBuilder = scenario("Checkout journey")
        .exec(Auth.login, Catalog.browse, Cart.addProduct, Checkout.placeOrder)
        .exec { session ->
            // getString returns String? in Kotlin: the attribute may be missing
            println("${session.getString("username")} ordered ${session.getString("productName") ?: "?"}: ${session.getString("orderId")}")
            session
        }

    init {
        setUp(journey.injectOpen(atOnceUsers(Settings.USERS)))
            .protocols(Protocols.SHOPLITE)
            .assertions(global().failedRequests().count().shouldBe(0L))
    }
}
