import { getEnvironmentVariable, getParameter } from "@gatling.io/core";

// Appendix B.2: every knob of the suite in one place (the TypeScript twin of config/Settings.java).
// Pass them as key=value after "npx gatling run", for example: npx gatling run --simulation checkoutJourney users=3

// baseUrl=... wins, then the SHOPLITE_URL environment variable, then localhost:8080
export const BASE_URL = getParameter("baseUrl", getEnvironmentVariable("SHOPLITE_URL", "http://localhost:8080"));

// users=3 : how many virtual users arrive at once (default 1)
export const USERS = parseInt(getParameter("users", "1"), 10);

// searchTerm=bag : what every shopper searches for (default shoe)
export const SEARCH_TERM = getParameter("searchTerm", "shoe");

// password=... : the seed password of every ShopLite account (default shoplite)
export const PASSWORD = getParameter("password", "shoplite");
