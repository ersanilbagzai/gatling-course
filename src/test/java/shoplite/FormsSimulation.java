package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class FormsSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Forms and uploads")
      .exec(session -> session.set("username", "user0001"))
      // 1. Form login: a postcard (application/x-www-form-urlencoded)
      .exec(http("Login page").get("/shop/login")
          .check(css("input[name=_csrf]", "value").saveAs("csrf")))
      .exec(http("Form login").post("/shop/login")
          .formParam("username", "#{username}")
          .formParam("password", "shoplite")
          .formParam("_csrf", "#{csrf}")
          .check(css("h1").is("Products")))
      // 2. Multipart upload: a parcel (multipart/form-data)
      .exec(http("API login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .exec(http("Upload image").post("/api/products/1/image")
          .header("Authorization", "Bearer #{token}")
          .formUpload("file", "images/mug.png")
          .check(jsonPath("$.contentType").is("image/png"), bodyString().saveAs("upload")))
      .exec(session -> {
        System.out.println("Upload answer: " + session.getString("upload"));
        return session;
      });

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
