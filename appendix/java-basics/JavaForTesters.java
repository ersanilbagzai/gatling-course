import static java.lang.String.format;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * Appendix E.1: the Java that a Gatling simulation uses, in one file, without Gatling.
 * Run it from the project folder: java appendix/java-basics/JavaForTesters.java
 * Another address: java -DbaseUrl=http://localhost:8080 appendix/java-basics/JavaForTesters.java
 */
public class JavaForTesters {

  // 1. A class that only holds constants, like shoplite.config.Settings
  static final class Settings {
    private Settings() {} // nobody creates a Settings object

    // -DbaseUrl=... : where ShopLite runs (default http://localhost:8080)
    static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:8080");

    // -Dusers=3 : how many feeder records to make (default 3)
    static final int USERS = Integer.getInteger("users", 3);
  }

  // 2. An immutable object: set() returns a NEW Basket and leaves this one as it was.
  //    Gatling's Session and every Gatling builder work the same way
  static final class Basket {
    private final Map<String, Object> attributes;

    Basket(Map<String, Object> attributes) {
      this.attributes = Map.copyOf(attributes);
    }

    Basket set(String key, Object value) {
      Map<String, Object> copy = new HashMap<>(attributes);
      copy.put(key, value);
      return new Basket(copy);
    }

    @Override
    public String toString() {
      return attributes.toString();
    }
  }

  public static void main(String[] args) throws Exception {
    // 3. Static import: format(...) instead of String.format(...), like scenario(...) from CoreDsl.*
    System.out.println("3 static import : " + format("user%04d", 7));

    // 4. A lambda: a small function handed to someone else, like exec(session -> session.set(...))
    Function<Basket, Basket> pickUser = basket -> basket.set("username", format("user%04d", 1));
    Basket empty = new Basket(Map.of());
    Basket filled = pickUser.apply(empty);
    System.out.println("4 lambda        : before " + empty + ", after " + filled);

    // 5. Immutability: calling set() and ignoring the result changes nothing
    empty.set("username", "lost");
    System.out.println("5 result ignored: still " + empty);

    // 6. Collections: List.of(...) is read-only, so copy it before adding (OrderHistorySimulation)
    List<String> ids = List.of("1", "2");
    try {
      ids.add("3");
    } catch (UnsupportedOperationException e) {
      System.out.println("6 List.of add   : " + e.getClass().getSimpleName());
    }
    List<String> all = new ArrayList<>(ids);
    all.add("3");
    System.out.println("6 copy, then add: " + all);

    // 7. An Iterator of Maps is all a Gatling feeder is (UniqueShoppersSimulation)
    Iterator<Map<String, Object>> accounts = IntStream.rangeClosed(1, Settings.USERS)
        .mapToObj(i -> Map.<String, Object>of("username", format("user%04d", i), "productId", i))
        .iterator();
    while (accounts.hasNext()) {
      System.out.println("7 feeder record : " + accounts.next());
    }

    // 8. A builder: one call per detail, then build(), like http("...").get(...).header(...)
    HttpClient client = HttpClient.newBuilder()
        .version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(Duration.ofSeconds(5))
        .build();
    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(Settings.BASE_URL + "/api/products/1"))
        .header("Accept", "application/json")
        .GET()
        .build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    System.out.println("8 builder + GET : " + response.statusCode() + " " + response.body());
  }
}
