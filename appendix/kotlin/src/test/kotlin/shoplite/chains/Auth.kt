package shoplite.chains

import io.gatling.javaapi.core.ChainBuilder
import io.gatling.javaapi.core.CoreDsl.exec
import shoplite.endpoints.ApiEndpoints

/** Writes: username, token. */
object Auth {

    // Each virtual user takes its own account: user 1 -> user0001, user 2 -> user0002
    val login: ChainBuilder =
        exec { session -> session.set("username", "user%04d".format(session.userId())) }
            .exec(ApiEndpoints.login)
}
