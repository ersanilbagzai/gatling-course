import { Session, atOnceUsers, getParameter, global, scenario, simulation } from "@gatling.io/core";
import { grpc, response, statusCode } from "@gatling.io/grpc";

// Appendix B.4: lecture 13.5's stock checker over gRPC, in TypeScript (@gatling.io/grpc).
// The contract is protobuf/shoplite/stock/stock.proto: the CLI compiles every .proto under protobuf/ before the run.
// Needs the course's stock server on localhost:50051 (see lecture 13.5). Community Edition stops at the 6th user
export default simulation((setUp) => {
  // users=3 : users arriving at once (default 3). photoKb=6000 : size of the photo reply in KB
  const users = parseInt(getParameter("users", "3"), 10);
  const photoKb = parseInt(getParameter("photoKb", "6000"), 10);

  // Where the stock service runs, plaintext, and the key every call must carry
  const stockServer = grpc
    .serverConfiguration("stock")
    .forAddress(getParameter("grpcHost", "localhost"), 50051)
    .usePlaintext()
    .asciiHeader("x-shop-key")
    .value("course-key");

  const grpcProtocol = grpc.serverConfigurations(stockServer);

  // Methods are named "package.Service/Method" from the .proto. Messages are plain objects with the .proto field names.
  // A reply is a plain object too: compare inside the function (gt() on it fails, Gatling can't tell its type)
  const watchStock = grpc("Watch stock")
    .serverStream("shoplite.stock.StockService/WatchStock")
    .check(response((reply: any) => reply.available > 0).is(true));

  const checker = scenario("Stock checker")
    .exec((session) => session.set("productId", (session.userId() % 500) + 1))
    .exec(
      grpc("Get stock")
        .unary("shoplite.stock.StockService/GetStock")
        .send((session: Session) => ({ product_id: session.get<number>("productId") }))
        .check(statusCode().is("OK"), response((reply: any) => reply.available > 0).is(true)),
      grpc("Get photo")
        .unary("shoplite.stock.StockService/GetPhoto")
        .send({ product_id: 1, size_kb: photoKb })
        .check(response((reply: any) => reply.data.length).is(photoKb * 1024)),
      watchStock.send((session: Session) => ({ product_id: session.get<number>("productId") })),
      watchStock.awaitStreamEnd()
    );

  setUp(checker.injectOpen(atOnceUsers(users)))
    .protocols(grpcProtocol)
    .assertions(global().failedRequests().count().is(0));
});
