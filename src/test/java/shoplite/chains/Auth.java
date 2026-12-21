package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.endpoints.ApiEndpoints;

/** Writes: username, token. */
public final class Auth {

  // Each virtual user takes its own account: user 1 is user0001
  public static final ChainBuilder login =
      exec(session -> session.set("username", String.format("user%04d", session.userId())))
          .exec(ApiEndpoints.login);
}
