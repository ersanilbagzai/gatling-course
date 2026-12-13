package shoplite.grpc;

import com.google.protobuf.ByteString;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.ServerInterceptors;
import io.grpc.Status;
import io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import shoplite.stock.PhotoReply;
import shoplite.stock.PhotoRequest;
import shoplite.stock.StockReply;
import shoplite.stock.StockRequest;
import shoplite.stock.StockServiceGrpc;

/**
 * Lecture 13.5: a tiny stand-in for the warehouse's gRPC stock service. ShopLite has no gRPC API.
 * Run it in its own Terminal tab, from the project folder:
 * ./mvnw -q test-compile org.codehaus.mojo:exec-maven-plugin:3.8.0:java -Dexec.mainClass=shoplite.grpc.StockServer -Dexec.classpathScope=test
 */
public class StockServer extends StockServiceGrpc.StockServiceImplBase {

  static final Metadata.Key<String> SHOP_KEY = Metadata.Key.of("x-shop-key", Metadata.ASCII_STRING_MARSHALLER);

  private final ScheduledExecutorService timer = Executors.newScheduledThreadPool(2);

  // unary: the stock of one product, or NOT_FOUND for an id ShopLite doesn't have
  @Override
  public void getStock(StockRequest request, StreamObserver<StockReply> reply) {
    int id = request.getProductId();
    if (id < 1 || id > 500) {
      reply.onError(Status.NOT_FOUND.withDescription("no product " + id).asRuntimeException());
      return;
    }
    reply.onNext(StockReply.newBuilder().setProductId(id).setAvailable(id % 50 + 3).build());
    reply.onCompleted();
  }

  // server streaming: three stock updates, 300 ms apart, then the server ends the stream
  @Override
  public void watchStock(StockRequest request, StreamObserver<StockReply> reply) {
    int id = request.getProductId();
    for (int i = 0; i < 3; i++) {
      int available = id % 50 + 3 - i;
      boolean last = i == 2;
      timer.schedule(() -> {
        reply.onNext(StockReply.newBuilder().setProductId(id).setAvailable(available).build());
        if (last) {
          reply.onCompleted();
        }
      }, 300L * (i + 1), TimeUnit.MILLISECONDS);
    }
  }

  // unary with a big reply: size_kb kilobytes of photo bytes
  @Override
  public void getPhoto(PhotoRequest request, StreamObserver<PhotoReply> reply) {
    byte[] data = new byte[request.getSizeKb() * 1024];
    reply.onNext(PhotoReply.newBuilder().setData(ByteString.copyFrom(data)).build());
    reply.onCompleted();
  }

  // every call must carry the header x-shop-key: course-key
  static final ServerInterceptor CHECK_KEY = new ServerInterceptor() {
    @Override
    public <Q, R> ServerCall.Listener<Q> interceptCall(
        ServerCall<Q, R> call, Metadata headers, ServerCallHandler<Q, R> next) {
      if (!"course-key".equals(headers.get(SHOP_KEY))) {
        call.close(Status.UNAUTHENTICATED.withDescription("missing or wrong x-shop-key"), new Metadata());
        return new ServerCall.Listener<Q>() {};
      }
      return next.startCall(call, headers);
    }
  };

  public static void main(String[] args) throws Exception {
    // plaintext, on this machine only
    Server server = NettyServerBuilder.forAddress(new InetSocketAddress("localhost", 50051))
        .addService(ServerInterceptors.intercept(new StockServer(), CHECK_KEY))
        .build()
        .start();
    System.out.println("Stock service (gRPC, plaintext) on localhost:50051");
    server.awaitTermination();
  }
}
