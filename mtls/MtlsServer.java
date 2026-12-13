import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsExchange;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;
import java.io.FileInputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.concurrent.Executors;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

/**
 * Lecture 9.5: a tiny HTTPS server that only talks to clients with a trusted certificate.
 * Run it from the project folder: java mtls/MtlsServer.java
 */
public class MtlsServer {

  public static void main(String[] args) throws Exception {
    char[] pass = "changeit".toCharArray();

    // Who I am: the server key and certificate
    KeyStore serverKeys = KeyStore.getInstance("PKCS12");
    serverKeys.load(new FileInputStream("mtls/server.p12"), pass);
    KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
    kmf.init(serverKeys, pass);

    // Whom I trust: the client certificates
    KeyStore trusted = KeyStore.getInstance("PKCS12");
    trusted.load(new FileInputStream("mtls/server-trust.p12"), pass);
    TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    tmf.init(trusted);

    SSLContext tls = SSLContext.getInstance("TLS");
    tls.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);

    HttpsServer server = HttpsServer.create(new InetSocketAddress("localhost", 8443), 0);
    server.setHttpsConfigurator(new HttpsConfigurator(tls) {
      @Override
      public void configure(HttpsParameters params) {
        var ssl = tls.getDefaultSSLParameters();
        ssl.setNeedClientAuth(true); // no client certificate, no connection
        params.setSSLParameters(ssl);
      }
    });

    // Answer with the name on the client's certificate
    server.createContext("/whoami", exchange -> {
      String who = ((HttpsExchange) exchange).getSSLSession().getPeerPrincipal().getName();
      byte[] body = ("{\"client\":\"" + who + "\"}").getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, body.length);
      exchange.getResponseBody().write(body);
      exchange.close();
    });
    server.setExecutor(Executors.newFixedThreadPool(4));
    server.start();
    System.out.println("mTLS server on https://localhost:8443/whoami (client certificate required)");
  }
}
