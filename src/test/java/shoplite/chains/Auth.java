package shoplite.chains;

import static io.gatling.javaapi.core.CoreDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import shoplite.config.Settings;
import shoplite.endpoints.ApiEndpoints;

/** Writes: username, token, refreshToken, tokenExpiresAt. */
public final class Auth {

  private Auth() {}

  // Each virtual user takes its own account: user 1 -> user0001, user 2 -> user0002
  public static final ChainBuilder login =
      exec(session -> session.set("username", String.format("user%04d", session.userId())))
          .exec(ApiEndpoints.login);

  // Reads tokenExpiresAt and refreshToken. Refreshes the token when it has
  // less than Settings.REFRESH_BEFORE seconds left, so no request ever carries an expired token
  public static final ChainBuilder refreshIfExpiring =
      doIf(session -> System.currentTimeMillis()
              > session.getLong("tokenExpiresAt") - Settings.REFRESH_BEFORE * 1000L)
          .then(exec(ApiEndpoints.refresh));
}
