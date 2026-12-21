import static java.lang.String.format;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

public class JavaForGatling {

  // 1. A method: a named action. It takes a text and gives back a text
  static String greet(String name) {
    return "Hello " + name;
  }

  public static void main(String[] args) {
    System.out.println("1 method        : " + greet("Gatling"));

    // 2. Static import: format(...) instead of String.format(...)
    System.out.println("2 static import : " + format("user%04d", 1));

    // 3. Chained calls: every call returns a new text
    String shop = "ShopLite";
    shop.concat(" Express").toUpperCase();
    System.out.println("3 result lost   : " + shop);

    String kept = shop
        .concat(" Express")
        .toUpperCase();
    System.out.println("3 result kept   : " + kept);

    // 4. Lambda: a small function, saved now, run later
    IntUnaryOperator addOne = x -> x + 1;
    System.out.println("4 lambda        : " + addOne.applyAsInt(1));

    // 5. List and Map
    List<String> ids = List.of("1", "2");
    Map<String, String> user = Map.of("username", "user0001");
    System.out.println("5 list          : " + ids);
    System.out.println("5 map           : " + user.get("username"));

    // 6. Duration: a length of time
    System.out.println("6 duration      : " + Duration.ofSeconds(30).toMillis() + " ms");
  }
}
