package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

// Ready-made steps. They use checks, which the course teaches a little later.
public final class ShopLogin {

  // Logs user0001 in through the API. Leaves "username" and "token" on the notepad
  public static final ChainBuilder signIn = exec(session -> session.set("username", "user0001"))
      .exec(http("API login")
          .post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")));

  // Opens the login page. Leaves its hidden form value on the notepad as "csrf"
  public static final ChainBuilder openLoginPage = exec(http("Login page")
      .get("/shop/login")
      .check(css("input[name=_csrf]", "value").saveAs("csrf")));
}
