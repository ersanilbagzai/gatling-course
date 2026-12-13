package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.jdbc.JdbcDsl.*;

import io.gatling.javaapi.core.*;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

public class JdbcFeederSimulation extends Simulation {

  // A copy of ShopLite's user table: H2 in memory, filled by db/shoplite-users.sql on connect
  static final String DB_URL =
      "jdbc:h2:mem:shopdb;INIT=RUNSCRIPT FROM 'classpath:db/shoplite-users.sql'";

  // Runs once, when the simulation starts. One record per row.
  // Accounts 1001 to 2000 are kept for load tests. The alias keeps the key lower case
  FeederBuilder<Object> accounts = jdbcFeeder(
      DB_URL, "sa", "",
      "SELECT username AS \"username\" FROM app_user WHERE id > 1000 ORDER BY id");

  ScenarioBuilder shoppers = scenario("Shoppers from the database")
      .feed(accounts)
      .exec(ApiEndpoints.login)
      .exitHereIfFailed()
      .exec(session -> {
        System.out.println(session.getString("username") + " logged in");
        return session;
      });

  {
    setUp(shoppers.injectOpen(atOnceUsers(Settings.USERS))).protocols(Protocols.SHOPLITE);
  }
}
