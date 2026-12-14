import { exec } from "@gatling.io/core";
import * as api from "./endpoints";

// Appendix B.2: the four reusable chains of lecture 6.4. All of them share one virtual user's session

// Writes: username, token. Each virtual user takes its own account: user 1 -> user0001, user 2 -> user0002
export const login = exec((session) => session.set("username", `user${String(session.userId()).padStart(4, "0")}`)).exec(
  api.login
);

// Writes: productId, productName. Search, read the results for 1 to 2 seconds, open the first product
export const browse = exec(api.search).pause(1, 2).exec(api.product);

// Reads: token, productId. Writes: cartId. Add one of the chosen product, then look at the cart for a second
export const addProduct = exec(api.addToCart).pause(1);

// Reads: token, cartId. Writes: orderId. Place the order, then read it back
export const placeOrder = exec(api.checkout).exec(api.getOrder);
