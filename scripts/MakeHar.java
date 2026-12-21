import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plays ShopLite's web shop like a browser (cookies, redirects, the CSS file, think time) and
 * writes every request and response to a HAR 1.2 file, the format Chrome's "Save all as HAR" makes.
 * For the Recorder lectures, when you can't or don't want to record a real browser.
 * Usage: java scripts/MakeHar.java web har/web-checkout.har
 *        java scripts/MakeHar.java two-items har/two-item-checkout.har
 */
public class MakeHar {

  static final String BASE = System.getProperty("baseUrl", "http://localhost:8080");
  static final String UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 "
      + "(KHTML, like Gecko) Chrome/131.0 Safari/537.36";
  static final HttpClient CLIENT =
      HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
  static final Map<String, String> COOKIES = new LinkedHashMap<>();
  static final List<String> ENTRIES = new ArrayList<>();

  public static void main(String[] args) throws Exception {
    boolean twoItems = args[0].equals("two-items");
    String html = page("GET", "/shop/login", null, null);
    Thread.sleep(3200); // typing the password
    html = page("POST", "/shop/login", form("_csrf", csrf(html), "username",
        twoItems ? "user0002" : "user0001", "password", "shoplite"), "/shop/login");
    Thread.sleep(2100);
    for (String term : twoItems ? List.of("bag", "shirt") : List.of("shoe")) {
      html = page("GET", "/shop/products?q=" + term, null, "/shop/products");
      Thread.sleep(4300); // reading the results
      html = page("POST", "/shop/cart/add", form("_csrf", csrf(html), "productId",
          value(html, "productId")), "/shop/products?q=" + term);
      Thread.sleep(2600);
    }
    html = page("GET", "/shop/checkout", null, "/shop/cart");
    Thread.sleep(5400); // filling in the address
    html = page("POST", "/shop/checkout", form("_csrf", csrf(html), "cartId", value(html, "cartId"),
        "fullName", "Test Shopper", "address", "1 Test Street"), "/shop/checkout");
    String har = "{\"log\":{\"version\":\"1.2\",\"creator\":{\"name\":\"MakeHar.java\",\"version\":\"1.0\"},"
        + "\"pages\":[],\"entries\":[\n" + String.join(",\n", ENTRIES) + "\n]}}\n";
    Path out = Path.of(args[1]);
    if (out.getParent() != null) Files.createDirectories(out.getParent());
    Files.writeString(out, har);
    System.out.println(ENTRIES.size() + " entries written to " + args[1]);
  }

  // A page, then the stylesheet it links to, like a browser
  static String page(String method, String path, String form, String referer) throws Exception {
    String html = call(method, path, form, referer, "text/html");
    call("GET", "/css/shop.css", null, path, "text/css,*/*;q=0.1");
    return html;
  }

  static String call(String method, String path, String form, String referer, String accept)
      throws Exception {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("User-Agent", UA);
    headers.put("Accept", accept);
    headers.put("Accept-Language", "en-GB,en;q=0.9");
    if (referer != null) headers.put("Referer", BASE + referer);
    if (!COOKIES.isEmpty()) {
      headers.put("Cookie", COOKIES.entrySet().stream()
          .map(c -> c.getKey() + "=" + c.getValue()).reduce((a, b) -> a + "; " + b).get());
    }
    if (form != null) {
      headers.put("Content-Type", "application/x-www-form-urlencoded");
      headers.put("Origin", BASE);
    }
    HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(BASE + path))
        .method(method, form == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(form));
    headers.forEach(request::header);
    String started = Instant.now().toString();
    long t0 = System.nanoTime();
    HttpResponse<String> response = CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
    long ms = (System.nanoTime() - t0) / 1_000_000;
    for (String setCookie : response.headers().allValues("set-cookie")) {
      String[] nameValue = setCookie.split(";")[0].split("=", 2);
      COOKIES.put(nameValue[0], nameValue[1]);
    }
    String location = response.headers().firstValue("location").orElse("");
    ENTRIES.add(entry(started, ms, method, path, headers, form, response, location));
    if (!location.isEmpty() && response.statusCode() / 100 == 3) {
      return call("GET", URI.create(location).getRawPath(), null, referer, "text/html");
    }
    return response.body();
  }

  static String entry(String started, long ms, String method, String path, Map<String, String> headers,
      String form, HttpResponse<String> response, String location) {
    StringBuilder json = new StringBuilder("{\"startedDateTime\":" + q(started) + ",\"time\":" + ms
        + ",\"request\":{\"method\":" + q(method) + ",\"url\":" + q(BASE + path)
        + ",\"httpVersion\":\"HTTP/1.1\",\"cookies\":[],\"headersSize\":-1,\"bodySize\":"
        + (form == null ? 0 : form.length()) + ",\"headers\":" + pairs(headers) + ",\"queryString\":"
        + pairs(params(URI.create(BASE + path).getRawQuery())));
    if (form != null) {
      json.append(",\"postData\":{\"mimeType\":\"application/x-www-form-urlencoded\",\"text\":")
          .append(q(form)).append(",\"params\":").append(pairs(params(form))).append("}");
    }
    Map<String, String> responseHeaders = new LinkedHashMap<>();
    response.headers().map().forEach((k, v) -> responseHeaders.put(k, String.join(", ", v)));
    String mime = response.headers().firstValue("content-type").orElse("");
    return json.append("},\"response\":{\"status\":").append(response.statusCode())
        .append(",\"statusText\":\"\",\"httpVersion\":\"HTTP/1.1\",\"cookies\":[],\"headers\":")
        .append(pairs(responseHeaders)).append(",\"content\":{\"size\":").append(response.body().length())
        .append(",\"mimeType\":").append(q(mime)).append(",\"text\":").append(q(response.body()))
        .append("},\"redirectURL\":").append(q(location))
        .append(",\"headersSize\":-1,\"bodySize\":").append(response.body().length())
        .append("},\"cache\":{},\"timings\":{\"send\":0,\"wait\":").append(ms).append(",\"receive\":0}}")
        .toString();
  }

  static String form(String... keyValues) {
    StringBuilder body = new StringBuilder();
    for (int i = 0; i < keyValues.length; i += 2) {
      if (body.length() > 0) body.append('&');
      body.append(URLEncoder.encode(keyValues[i], StandardCharsets.UTF_8)).append('=')
          .append(URLEncoder.encode(keyValues[i + 1], StandardCharsets.UTF_8));
    }
    return body.toString();
  }

  static Map<String, String> params(String query) {
    Map<String, String> map = new LinkedHashMap<>();
    if (query == null || query.isEmpty()) return map;
    for (String pair : query.split("&")) {
      String[] kv = pair.split("=", 2);
      map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
          kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
    }
    return map;
  }

  static String csrf(String html) {
    return value(html, "_csrf");
  }

  static String value(String html, String name) {
    Matcher m = Pattern.compile("name=\"" + name + "\" value=\"([^\"]+)\"").matcher(html);
    if (!m.find()) throw new IllegalStateException("No " + name + " on the page");
    return m.group(1);
  }

  static String pairs(Map<String, String> map) {
    List<String> items = new ArrayList<>();
    map.forEach((k, v) -> items.add("{\"name\":" + q(k) + ",\"value\":" + q(v) + "}"));
    return "[" + String.join(",", items) + "]";
  }

  static String q(String s) {
    StringBuilder out = new StringBuilder("\"");
    for (char c : s.toCharArray()) {
      switch (c) {
        case '"': out.append("\\\""); break;
        case '\\': out.append("\\\\"); break;
        case '\n': out.append("\\n"); break;
        case '\r': out.append("\\r"); break;
        case '\t': out.append("\\t"); break;
        default: if (c < 0x20) out.append(String.format("\\u%04x", (int) c)); else out.append(c);
      }
    }
    return out.append('"').toString();
  }
}
