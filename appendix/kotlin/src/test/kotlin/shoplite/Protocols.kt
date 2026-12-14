package shoplite

import io.gatling.javaapi.http.HttpDsl.http
import io.gatling.javaapi.http.HttpProtocolBuilder

object Protocols {

    // One HTTP protocol, shared by every ShopLite simulation.
    // -DbaseUrl wins, then the SHOPLITE_URL environment variable (CI), then localhost:8080
    val SHOPLITE: HttpProtocolBuilder = http
        .baseUrl(System.getProperty("baseUrl") ?: System.getenv("SHOPLITE_URL") ?: "http://localhost:8080")
        .acceptHeader("application/json")
        .userAgentHeader("ShopLite-Gatling-Course")
}
