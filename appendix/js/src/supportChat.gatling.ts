import { constantUsersPerSec, exec, getParameter, global, jsonPath, pause, scenario, simulation } from "@gatling.io/core";
import { ws } from "@gatling.io/http";
import * as api from "./endpoints";
import { BASE_URL } from "./config";
import { shoplite } from "./protocols";

// Appendix B.4: lecture 13.2's support chat over a WebSocket, in TypeScript. WebSocket is part of @gatling.io/http
export default simulation((setUp) => {
  // chatRate=2 : chat users arriving per second (default 2). duration=20 : seconds of arrivals (default 20)
  const chatRate = parseFloat(getParameter("chatRate", "2"));
  const duration = parseInt(getParameter("duration", "20"), 10);

  // Our HTTP protocol plus the WebSocket address (http://host:port becomes ws://host:port)
  const chatProtocol = shoplite
    .wsBaseUrl(getParameter("wsBaseUrl", BASE_URL.replace(/^http/, "ws")))
    // keep up to 10 early messages for 5 s, so a later setCheck still sees them
    .wsSetCheckBuffer(10, 5);

  const chat = scenario("Support chat").exec(
    // 1. Open the chat. The server pushes a welcome message on its own
    ws("Open chat").connect("/ws/chat"),
    // 2. Meanwhile the page loads the products (plain HTTP, same virtual user)
    exec(api.search),
    // 3. Now wait for the welcome, without sending anything
    ws("Wait for welcome")
      .setCheck()
      .await(5)
      .on(ws.checkTextMessage("Welcome").check(jsonPath("$.text").is("Welcome to ShopLite support. How can we help?"))),
    pause(1),
    // 4. Ask a question and wait for the bot's answer
    ws("Ask about my order")
      .sendText(`{"text":"Where is my order?"}`)
      .await(5)
      .on(ws.checkTextMessage("Agent reply").check(jsonPath("$.text").is("Thanks, an agent will look at: Where is my order?"))),
    pause(1),
    // 5. Say bye: the bot answers, then the server closes the socket
    ws("Say bye")
      .sendText(`{"text":"bye"}`)
      .await(5)
      .on(ws.checkTextMessage("Goodbye").check(jsonPath("$.text").is("Goodbye!"))),
    ws("Close chat").close()
  );

  setUp(chat.injectOpen(constantUsersPerSec(chatRate).during(duration)))
    .protocols(chatProtocol)
    .assertions(global().failedRequests().count().is(0));
});
