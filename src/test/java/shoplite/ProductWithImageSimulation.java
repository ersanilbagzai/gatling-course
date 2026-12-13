package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ProductWithImageSimulation extends Simulation {

  ScenarioBuilder scn = scenario("Create product with image")
      .exec(session -> session.set("username", "user0001"))
      .exec(http("Login").post("/api/auth/login")
          .body(StringBody("{\"username\":\"#{username}\",\"password\":\"shoplite\"}")).asJson()
          .check(jsonPath("$.accessToken").saveAs("token")))
      .group("New product").on(
          exec(http("Create product").post("/api/products")
              .header("Authorization", "Bearer #{token}")
              .body(ElFileBody("bodies/product.json")).asJson()
              .check(status().is(201), jsonPath("$.id").saveAs("productId"))),
          exec(http("Upload image").post("/api/products/#{productId}/image")
              .header("Authorization", "Bearer #{token}")
              .formUpload("file", "images/mug.png")
              .check(jsonPath("$.contentType").is("image/png"))),
          exec(http("Get product").get("/api/products/#{productId}")
              .check(jsonPath("$.imageName").is("mug.png"))));

  {
    setUp(scn.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
