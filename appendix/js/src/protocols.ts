import { http } from "@gatling.io/http";
import { BASE_URL } from "./config";

// One HTTP protocol, shared by every ShopLite simulation (the twin of Protocols.java)
export const shoplite = http
  .baseUrl(BASE_URL)
  .acceptHeader("application/json")
  .userAgentHeader("ShopLite-Gatling-Course");
