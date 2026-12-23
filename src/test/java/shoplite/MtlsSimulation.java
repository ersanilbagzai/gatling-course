package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import shoplite.config.Settings;

public class MtlsSimulation extends Simulation {

  // Not ShopLite: the tiny mTLS server from the mtls folder (start it first)
  HttpProtocolBuilder mtls = http
      .baseUrl("https://localhost:8443")
      .acceptHeader("application/json")
      // One PKCS#12 file, one key per virtual user: user 1 gets alias user0001, user 2 gets user0002 ...
      .perUserKeyManagerFactory("keys/clients.p12", "changeit");

  ScenarioBuilder whoAmI = scenario("Client certificates")
      .exec(session -> session.set("username", String.format("user%04d", session.userId())))
      .exec(http("Who am I")
          .get("/whoami")
          // The server read the name on MY certificate
          .check(jsonPath("$.client").isEL("CN=#{username}")));

  {
    setUp(whoAmI.injectOpen(atOnceUsers(Settings.USERS))).protocols(mtls);
  }
}
