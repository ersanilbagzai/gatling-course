package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.time.Duration;
import shoplite.endpoints.ApiEndpoints;

/** Lecture 13.2: the ShopLite support chat over a WebSocket. */
public class SupportChatSimulation extends Simulation {

  // -DchatRate=2 : chat users arriving per second (default 2)
  static final double CHAT_RATE = Double.parseDouble(System.getProperty("chatRate", "2"));

  // -Dduration=20 : seconds of arrivals (default 20)
  static final int DURATION = Integer.getInteger("duration", 20);

  // Our HTTP protocol plus the WebSocket address
  HttpProtocolBuilder chatProtocol = Protocols.SHOPLITE
      .wsBaseUrl(System.getProperty("wsBaseUrl", "ws://localhost:8080"))
      // keep up to 10 early messages for 5 s, so a later setCheck still sees them
      .wsSetCheckBuffer(10, Duration.ofSeconds(5));

  ScenarioBuilder chat = scenario("Support chat")
      .exec(
          // 1. Open the chat. The server pushes a welcome message on its own
          ws("Open chat").connect("/ws/chat"),
          // 2. Meanwhile the page loads the products (plain HTTP, same virtual user)
          exec(ApiEndpoints.search),
          // 3. Now wait for the welcome, without sending anything
          ws("Wait for welcome").setCheck().await(5).on(
              ws.checkTextMessage("Welcome")
                  .check(jsonPath("$.text").is("Welcome to ShopLite support. How can we help?"))),
          pause(1),
          // 4. Ask a question and wait for the bot's answer
          ws("Ask about my order")
              .sendText("{\"text\":\"Where is my order?\"}")
              .await(5).on(
                  ws.checkTextMessage("Agent reply")
                      .check(jsonPath("$.text").is("Thanks, an agent will look at: Where is my order?"))),
          pause(1),
          // 5. Say bye: the bot answers, then the server closes the socket
          ws("Say bye")
              .sendText("{\"text\":\"bye\"}")
              .await(5).on(
                  ws.checkTextMessage("Goodbye").check(jsonPath("$.text").is("Goodbye!"))),
          ws("Close chat").close());

  {
    setUp(chat.injectOpen(constantUsersPerSec(CHAT_RATE).during(DURATION)))
        .protocols(chatProtocol)
        .assertions(global().failedRequests().count().is(0L));
  }
}
