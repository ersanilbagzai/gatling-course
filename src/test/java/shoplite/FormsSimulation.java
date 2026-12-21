package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;

public class FormsSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Forms and uploads")
      .exec(ShopLogin.openLoginPage)
      .exec(http("Form login").post("/shop/login")
          .formParam("username", "user0001")
          .formParam("password", "shoplite")
          .formParam("_csrf", "#{csrf}"))
      .exec(ShopLogin.signIn)
      .exec(http("Upload image").post("/api/products/1/image")
          .header("Authorization", "Bearer #{token}")
          .bodyPart(StringBodyPart("details", "{\"alt\":\"A red mug\"}")
              .contentType("application/json"))
          .bodyPart(RawFileBodyPart("file", "images/mug.png")
              .contentType("image/png").fileName("mug.png"))
          .asMultipartForm());

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
