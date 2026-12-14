import { StringBody, getParameter, global, jsonPath, rampUsers, scenario, simulation } from "@gatling.io/core";
import { mqtt } from "@gatling.io/mqtt";

// Appendix B.4: lecture 13.6's delivery vans over MQTT, in TypeScript (@gatling.io/mqtt).
// Needs the Mosquitto broker from docker-compose.yml on localhost:1883. Community Edition stops at the 6th user
export default simulation((setUp) => {
  // users=5 : vans, one a second (default 5). brokerHost=localhost : where Mosquitto listens
  const users = parseInt(getParameter("users", "5"), 10);
  const brokerHost = getParameter("brokerHost", "localhost");

  const mqttProtocol = mqtt
    .broker(brokerHost, 1883)
    // a message answers a publish when both carry the same vanId
    .correlateBy(jsonPath("$.vanId"));

  const van = scenario("Delivery van")
    .exec((session) => session.set("vanId", `van-${session.userId()}`))
    .exec(
      mqtt("Connect").connect(),
      mqtt("Subscribe").subscribe("vans/#{vanId}/position"),
      // publish, then wait until the broker delivers the message back to us
      mqtt("Report position")
        .publish("vans/#{vanId}/position")
        .message(StringBody(`{"vanId":"#{vanId}","lat":52.52,"lon":13.40}`))
        .await(2)
        .check(jsonPath("$.lat").ofDouble().is(52.52))
    );

  setUp(van.injectOpen(rampUsers(users).during(users)))
    .protocols(mqttProtocol)
    .assertions(global().failedRequests().count().is(0));
});
