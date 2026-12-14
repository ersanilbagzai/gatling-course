package shoplite

import io.gatling.javaapi.core.CoreDsl.*
import io.gatling.javaapi.core.*
import io.gatling.javaapi.http.HttpDsl.*

// Appendix A.1: lecture 2.3's first simulation, in Kotlin. Same Java SDK classes, Kotlin syntax
class FirstKotlinSimulation : Simulation() {

    // -DbaseUrl wins, then the SHOPLITE_URL environment variable, then localhost:8080
    private val baseUrl = System.getProperty("baseUrl") ?: System.getenv("SHOPLITE_URL") ?: "http://localhost:8080"

    private val httpProtocol = http
        .baseUrl(baseUrl)
        .acceptHeader("application/json")
        .userAgentHeader("ShopLite-Gatling-Course")

    // Kotlin's own ${...} runs ONCE, when the class is built. Gatling's #{...} runs for every request
    private val searchTerm = System.getProperty("searchTerm", "shoe")

    private val shopper = scenario("First Kotlin shopper")
        .exec(
            http("Search products")
                .get("/api/products?q=${searchTerm}")
                .check(status().shouldBe(200), jsonPath("$.content[0].id").saveAs("productId"))
        )
        .pause(1)
        .exec(
            http("Product details")
                .get("/api/products/#{productId}")
                .check(jsonPath("$.name").saveAs("productName"))
        )
        // A Kotlin lambda: the last line is the value returned, so no "return" keyword
        .exec { session ->
            println("Picked ${session.getString("productName")} (id ${session.getString("productId")})")
            session
        }

    init {
        setUp(shopper.injectOpen(atOnceUsers(1)))
            .protocols(httpProtocol)
            .assertions(global().failedRequests().count().shouldBe(0L))
    }
}
