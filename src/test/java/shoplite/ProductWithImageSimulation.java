package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

public class ProductWithImageSimulation extends Simulation {

  ScenarioBuilder merchant = scenario("Create product with image")
      // Ready-made step: logs in, leaves "username" and "token" in the Session
      .exec(ShopLogin.signIn)
      // 1. JSON from a template. Gatling fills every #{...} blank
      .exec(http("Create product")
          .post("/api/products")
          .header("Authorization", "Bearer #{token}")
          .body(ElFileBody("bodies/product.json")).asJson()
          // Given line: keeps the new product's id in the Session
          .check(jsonPath("$.id").saveAs("productId")))
      // 2. The image, as one part of a multipart form
      .exec(http("Upload image")
          .post("/api/products/#{productId}/image")
          .header("Authorization", "Bearer #{token}")
          .bodyPart(RawFileBodyPart("file", "images/mug.png")
              .contentType("image/png")
              .fileName("mug.png"))
          .asMultipartForm());

  {
    setUp(merchant.injectOpen(atOnceUsers(1))).protocols(Protocols.SHOPLITE);
  }
}
