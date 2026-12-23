package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import shoplite.chains.WebShop;
import shoplite.config.Settings;

public class SessionLifecycleSimulation extends Simulation {

  // Reads #{csrf}. Spring ends the session; Gatling follows the redirect to /shop/login?logout
  HttpRequestActionBuilder logout = http("Logout")
      .post("/shop/logout")
      .formParam("_csrf", "#{csrf}")
      .check(css("p").is("You are signed out."));

  // A page that needs a live session. With a dead cookie ShopLite answers 302 to the login page
  HttpRequestActionBuilder cartWithOldCookie = http("Cart with old cookie")
      .get("/shop/cart")
      .disableFollowRedirect()
      .check(status().is(302), header("Location").is("/shop/login"));

  ScenarioBuilder returningShopper = scenario("Returning shopper")
      .exec(session -> session.set("username", String.format("user%04d", session.userId())))
      // Visit 1: log in, put something in the cart, log out
      .exec(WebShop.login, WebShop.addFirstResult)
      .exec(getCookieValue(CookieKey("JSESSIONID").saveAs("visit1")))
      .exec(logout)
      // The old session cookie is dead: put it back and try it
      .exec(addCookie(Cookie("JSESSIONID", "#{visit1}")))
      .exec(cartWithOldCookie)
      // Visit 2: close the browser, come back, log in again and buy
      .exec(flushCookieJar())
      .exec(WebShop.login)
      .exec(getCookieValue(CookieKey("JSESSIONID").saveAs("visit2")))
      .exec(session -> {
        System.out.println(session.getString("username") + " new session id after re-login: "
            + !session.getString("visit1").equals(session.getString("visit2")));
        return session;
      })
      .exec(WebShop.placeOrder);

  {
    setUp(returningShopper.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
