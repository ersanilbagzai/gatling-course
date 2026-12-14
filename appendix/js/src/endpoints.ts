import { StringBody, jsonPath } from "@gatling.io/core";
import { http, status } from "@gatling.io/http";
import { PASSWORD, SEARCH_TERM } from "./config";

// Appendix B.2: one constant per ShopLite API call: the request, its checks, and what it saves (lecture 6.4)

// Reads #{username}. Saves token
export const login = http("API login")
  .post("/api/auth/login")
  .body(StringBody(`{"username":"#{username}","password":"${PASSWORD}"}`))
  .asJson()
  .check(jsonPath("$.accessToken").saveAs("token"));

// Saves productId (the first result)
export const search = http("Search products")
  .get("/api/products")
  .queryParam("q", SEARCH_TERM)
  .check(jsonPath("$.content[0].id").saveAs("productId"));

// Reads #{productId}. Saves productName
export const product = http("Product details")
  .get("/api/products/#{productId}")
  .check(jsonPath("$.name").saveAs("productName"));

// Reads #{token} and #{productId}. Saves cartId
export const addToCart = http("Add to cart")
  .post("/api/cart/items")
  .header("Authorization", "Bearer #{token}")
  .body(StringBody(`{"productId":#{productId},"quantity":1}`))
  .asJson()
  .check(jsonPath("$.cartId").saveAs("cartId"));

// Reads #{token} and #{cartId}. Saves orderId
export const checkout = http("Checkout")
  .post("/api/checkout")
  .header("Authorization", "Bearer #{token}")
  .body(StringBody(`{"cartId":"#{cartId}"}`))
  .asJson()
  .check(status().is(201), jsonPath("$.orderId").saveAs("orderId"));

// Reads #{token} and #{orderId}
export const getOrder = http("Get order")
  .get("/api/orders/#{orderId}")
  .header("Authorization", "Bearer #{token}")
  .check(jsonPath("$.status").is("PLACED"));
