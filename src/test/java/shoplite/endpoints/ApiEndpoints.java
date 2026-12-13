package shoplite.endpoints;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.http.HttpRequestActionBuilder;
import shoplite.config.Settings;

/** One field per ShopLite API call: the request, its checks, and what it saves. */
public final class ApiEndpoints {

  private ApiEndpoints() {}

  // Reads #{username}. Saves token, refreshToken and tokenExpiresAt
  public static final HttpRequestActionBuilder login = http("API login")
      .post("/api/auth/login")
      .body(StringBody("{\"username\":\"#{username}\",\"password\":\"" + Settings.PASSWORD + "\"}")).asJson()
      .check(
          jsonPath("$.accessToken").saveAs("token"),
          jsonPath("$.refreshToken").saveAs("refreshToken"),
          jsonPath("$.expiresIn").ofInt()
              .transform(seconds -> System.currentTimeMillis() + seconds * 1000L)
              .saveAs("tokenExpiresAt"));

  // Reads #{refreshToken}. Saves a new token, refreshToken and tokenExpiresAt
  public static final HttpRequestActionBuilder refresh = http("Refresh token")
      .post("/api/auth/refresh")
      .body(StringBody("{\"refreshToken\":\"#{refreshToken}\"}")).asJson()
      .check(
          jsonPath("$.accessToken").saveAs("token"),
          jsonPath("$.refreshToken").saveAs("refreshToken"),
          jsonPath("$.expiresIn").ofInt()
              .transform(seconds -> System.currentTimeMillis() + seconds * 1000L)
              .saveAs("tokenExpiresAt"));

  // Reads #{token}. Saves cartId (ShopLite creates an empty cart if the user has none)
  public static final HttpRequestActionBuilder myCart = http("My cart")
      .get("/api/cart")
      .header("Authorization", "Bearer #{token}")
      .check(jsonPath("$.cartId").saveAs("cartId"));

  // Saves productId (the first result)
  public static final HttpRequestActionBuilder search = http("Search products")
      .get("/api/products").queryParam("q", Settings.SEARCH_TERM)
      .check(jsonPath("$.content[0].id").saveAs("productId"));

  // Reads #{page}. Saves productIds (every id on that page) and lastPage
  public static final HttpRequestActionBuilder searchResults = http("Search results")
      .get("/api/products")
      .queryParam("q", Settings.SEARCH_TERM)
      .queryParam("size", 5)
      .queryParam("page", "#{page}")
      .check(
          jsonPath("$.content[*].id").findAll().saveAs("productIds"),
          jsonPath("$.last").ofBoolean().saveAs("lastPage"));

  // Reads #{productId}. Saves productName, category and price
  public static final HttpRequestActionBuilder product = http("Product details")
      .get("/api/products/#{productId}")
      .check(
          jsonPath("$.name").saveAs("productName"),
          jsonPath("$.category").saveAs("category"),
          jsonPath("$.price").ofDouble().saveAs("price"));

  // Reads #{productId}. Same call as product, own name, so retries get their own row. Saves price
  public static final HttpRequestActionBuilder deal = http("Open deal")
      .get("/api/products/#{productId}")
      .check(jsonPath("$.price").ofDouble().saveAs("price"));

  // Reads #{token} and #{productId}. Saves cartId
  public static final HttpRequestActionBuilder addToCart = http("Add to cart")
      .post("/api/cart/items")
      .header("Authorization", "Bearer #{token}")
      .body(StringBody("{\"productId\":#{productId},\"quantity\":1}")).asJson()
      .check(jsonPath("$.cartId").saveAs("cartId"));

  // Reads #{token} and #{cartId}. Saves orderId
  public static final HttpRequestActionBuilder checkout = http("Checkout")
      .post("/api/checkout")
      .header("Authorization", "Bearer #{token}")
      .body(StringBody("{\"cartId\":\"#{cartId}\"}")).asJson()
      .check(status().is(201), jsonPath("$.orderId").saveAs("orderId"));

  // Reads #{token} and #{orderId}
  public static final HttpRequestActionBuilder getOrder = http("Get order")
      .get("/api/orders/#{orderId}")
      .header("Authorization", "Bearer #{token}")
      .check(jsonPath("$.status").is("PLACED"));
}
