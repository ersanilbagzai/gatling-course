import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lecture 14.6: a tiny TCP proxy that plays the shop's load balancer, with a connection limit.
 * Above the limit it answers a new connection with a TCP reset, like a proxy that ran out of
 * connection slots (HAProxy maxconn, NGINX worker_connections, a cloud LB quota).
 * Run it from the project folder: java scripts/ResetProxy.java 8090 localhost:8080 20
 */
public class ResetProxy {

  public static void main(String[] args) throws Exception {
    int listenPort = Integer.parseInt(args.length > 0 ? args[0] : "8090");
    String[] target = (args.length > 1 ? args[1] : "localhost:8080").split(":");
    int maxConnections = Integer.parseInt(args.length > 2 ? args[2] : "20");
    AtomicInteger open = new AtomicInteger();
    AtomicInteger resets = new AtomicInteger();

    try (ServerSocket server = new ServerSocket()) {
      server.setReuseAddress(true); // restart at once, even with old connections in TIME_WAIT
      server.bind(new InetSocketAddress("localhost", listenPort));
      System.out.println("ResetProxy on " + listenPort + " -> " + target[0] + ":" + target[1]
          + ", max " + maxConnections + " connections");
      while (true) {
        Socket client = server.accept();
        if (open.get() >= maxConnections) {
          // No free slot: close with RST instead of FIN
          client.setSoLinger(true, 0);
          client.close();
          System.out.println("full (" + maxConnections + "): reset #" + resets.incrementAndGet());
          continue;
        }
        open.incrementAndGet();
        Socket upstream = new Socket(target[0], Integer.parseInt(target[1]));
        // Copy bytes both ways; when either side closes, free the slot
        new Thread(() -> pump(client, upstream, open)).start();
        new Thread(() -> pump(upstream, client, null)).start();
      }
    }
  }

  static void pump(Socket from, Socket to, AtomicInteger open) {
    byte[] buffer = new byte[8192];
    try (InputStream in = from.getInputStream(); OutputStream out = to.getOutputStream()) {
      int n;
      while ((n = in.read(buffer)) != -1) {
        out.write(buffer, 0, n);
        out.flush();
      }
    } catch (Exception closed) {
      // one side went away
    } finally {
      try { from.close(); to.close(); } catch (Exception ignored) { }
      if (open != null) {
        open.decrementAndGet();
      }
    }
  }
}
