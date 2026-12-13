package shoplite;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.grpc.GrpcDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.grpc.*;
import io.grpc.Status;
import shoplite.stock.PhotoReply;
import shoplite.stock.PhotoRequest;
import shoplite.stock.StockReply;
import shoplite.stock.StockRequest;
import shoplite.stock.StockServiceGrpc;

/** Lecture 13.5: unary and server-streaming gRPC calls to the warehouse's stock service. */
public class GrpcStockSimulation extends Simulation {

  // -Dusers=3 : users arriving at once (default 3). Community Edition stops a gRPC test at the 6th user
  static final int USERS = Integer.getInteger("users", 3);

  // -DphotoKb=6000 : size of the photo reply in KB (default 6000, over gRPC's usual 4 MB limit)
  static final int PHOTO_KB = Integer.getInteger("photoKb", 6000);

  // Where the stock service runs, plaintext, and the key every call must carry
  GrpcServerConfigurationBuilder stockServer = grpc.serverConfiguration("stock")
      .forAddress("localhost", 50051)
      .usePlaintext()
      .asciiHeader("x-shop-key").value("course-key");

  GrpcProtocolBuilder grpcProtocol = grpc.serverConfigurations(stockServer);

  // A server stream is declared once, then used twice: send, then wait for the end
  GrpcServerStreamingServiceBuilder<StockRequest, StockReply> watchStock =
      grpc("Watch stock")
          .serverStream(StockServiceGrpc.getWatchStockMethod())
          .check(response(StockReply::getAvailable).gt(0));

  ScenarioBuilder scn = scenario("Stock checker")
      .exec(session -> session.set("productId", (int) (session.userId() % 500) + 1))
      .exec(
          grpc("Get stock")
              .unary(StockServiceGrpc.getGetStockMethod())
              .send(session -> StockRequest.newBuilder().setProductId(session.getInt("productId")).build())
              .check(
                  statusCode().is(Status.Code.OK),
                  response(StockReply::getAvailable).gt(0)),
          grpc("Get photo")
              .unary(StockServiceGrpc.getGetPhotoMethod())
              .send(PhotoRequest.newBuilder().setProductId(1).setSizeKb(PHOTO_KB).build())
              .check(response((PhotoReply r) -> r.getData().size()).is(PHOTO_KB * 1024)),
          watchStock.send(session -> StockRequest.newBuilder().setProductId(session.getInt("productId")).build()),
          watchStock.awaitStreamEnd());

  {
    setUp(scn.injectOpen(atOnceUsers(USERS)))
        .protocols(grpcProtocol)
        .assertions(global().failedRequests().count().is(0L));
  }
}
