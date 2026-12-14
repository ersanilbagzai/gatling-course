package shoplite.endpoints

import io.gatling.javaapi.core.CoreDsl.*
import io.gatling.javaapi.http.HttpDsl.*
import io.gatling.javaapi.http.HttpRequestActionBuilder
import shoplite.config.Settings

/** One property per ShopLite API call: the request, its checks, and what it saves. */
object ApiEndpoints {

    // Reads #{username}. Saves token. A Kotlin raw string: no escaped quotes.
    // ${Settings.PASSWORD} is Kotlin (filled in once); #{username} is Gatling (filled in per user)
    val login: HttpRequestActionBuilder = http("API login")
        .post("/api/auth/login")
        .body(StringBody("""{"username":"#{username}","password":"${Settings.PASSWORD}"}""")).asJson()
        .check(jsonPath("$.accessToken").saveAs("token"))

    // Saves productId (the first result)
    val search: HttpRequestActionBuilder = http("Search products")
        .get("/api/products").queryParam("q", Settings.SEARCH_TERM)
        .check(jsonPath("$.content[0].id").saveAs("productId"))

    // Reads #{productId}. Saves productName
    val product: HttpRequestActionBuilder = http("Product details")
        .get("/api/products/#{productId}")
        .check(jsonPath("$.name").saveAs("productName"))

    // Reads #{token} and #{productId}. Saves cartId
    val addToCart: HttpRequestActionBuilder = http("Add to cart")
        .post("/api/cart/items")
        .header("Authorization", "Bearer #{token}")
        .body(StringBody("""{"productId":#{productId},"quantity":1}""")).asJson()
        .check(jsonPath("$.cartId").saveAs("cartId"))

    // Reads #{token} and #{cartId}. Saves orderId. "is" is a Kotlin keyword: Gatling offers shouldBe
    val checkout: HttpRequestActionBuilder = http("Checkout")
        .post("/api/checkout")
        .header("Authorization", "Bearer #{token}")
        .body(StringBody("""{"cartId":"#{cartId}"}""")).asJson()
        .check(status().shouldBe(201), jsonPath("$.orderId").saveAs("orderId"))

    // Reads #{token} and #{orderId}
    val getOrder: HttpRequestActionBuilder = http("Get order")
        .get("/api/orders/#{orderId}")
        .header("Authorization", "Bearer #{token}")
        .check(jsonPath("$.status").shouldBe("PLACED"))
}
