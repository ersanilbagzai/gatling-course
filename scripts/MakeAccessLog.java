import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Capstone (lecture 19.1): makes the "production" data of the brief. Synthetic, nothing real:
 * documentation IP ranges (RFC 5737), no user names, random session ids, a fixed seed.
 *   capstone/data/hourly-sessions.csv          sessions and orders per hour of one normal Friday
 *   capstone/data/access-peak-hour-sample.log  every request of a 1% sample of the sessions that
 *                                              started in the peak hour, 18:00-19:00 UTC
 * Usage: java scripts/MakeAccessLog.java capstone/data
 */
public class MakeAccessLog {

  static final Random RANDOM = new Random(20261113L);
  static final LocalDateTime PEAK_HOUR = LocalDateTime.of(2026, 11, 13, 18, 0);
  static final DateTimeFormatter TIME =
      DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss.SSS Z", Locale.ENGLISH);
  static final String[] TERMS = {"shoe", "bag", "shirt", "watch", "book"};
  static final String[] APP_AGENTS = {"ShopLiteApp/4.2 (Android 15)", "ShopLiteApp/4.2 (iOS 26.1)"};
  static final String WEB_AGENT =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0 Safari/537.36";

  // Sessions per hour, 00:00 to 23:00. 240,000 in the day, 36,000 between 18:00 and 19:00
  static final int[] HOURLY = {3000, 1800, 1200, 900, 800, 1100, 2400, 5200, 8200, 10200, 11400, 12300,
      14000, 13900, 12100, 11800, 12300, 17600, 36000, 22200, 15600, 12300, 8400, 5300};

  public static void main(String[] args) throws IOException {
    Path dir = Path.of(args.length > 0 ? args[0] : "capstone/data");
    Files.createDirectories(dir);
    writeHourly(dir.resolve("hourly-sessions.csv"));
    writeSample(dir.resolve("access-peak-hour-sample.log"));
  }

  static void writeHourly(Path file) throws IOException {
    List<String> lines = new ArrayList<>();
    lines.add("hour,sessions,orders");
    for (int h = 0; h < 24; h++) {
      // About 15% of sessions buy; a little more in the evening, a little less at night
      double conversion = h == 18 ? 0.15 : 0.13 + RANDOM.nextInt(5) / 100.0;
      lines.add(String.format("%02d:00,%d,%d", h, HOURLY[h], Math.round(HOURLY[h] * conversion)));
    }
    Files.write(file, lines);
  }

  // One request of one session: when it was sent, and the log line without the time
  static final class Hit implements Comparable<Hit> {
    final double at;
    final String ip, method, path, agent, sid;
    final int status, bytes;
    final double seconds;

    Hit(double at, String ip, String method, String path, int status, int bytes, double seconds,
        String agent, String sid) {
      this.at = at; this.ip = ip; this.method = method; this.path = path; this.status = status;
      this.bytes = bytes; this.seconds = seconds; this.agent = agent; this.sid = sid;
    }

    public int compareTo(Hit other) {
      return Double.compare(at, other.at);
    }

    String line() {
      long millis = Math.round(at * 1000);
      String time = PEAK_HOUR.plusNanos(millis * 1_000_000L).atOffset(ZoneOffset.UTC).format(TIME);
      return String.format(Locale.ROOT, "%s - - [%s] \"%s %s HTTP/1.1\" %d %d \"-\" \"%s\" rt=%.3f sid=%s",
          ip, time, method, path, status, bytes, agent, seconds, sid);
    }
  }

  static void writeSample(Path file) throws IOException {
    // 1% of 36,000 = 360 sessions: 60% browse, 25% search, 10% buy in the app, 5% buy on the web site
    List<String> journeys = new ArrayList<>();
    add(journeys, "browse", 216);
    add(journeys, "search", 90);
    add(journeys, "appBuy", 36);
    add(journeys, "webBuy", 18);
    Collections.shuffle(journeys, RANDOM);

    // Arrivals are random (a Poisson process): 360 start times spread at random over the hour
    List<Double> starts = new ArrayList<>();
    for (int i = 0; i < journeys.size(); i++) {
      starts.add(RANDOM.nextDouble() * 3600);
    }
    Collections.sort(starts);

    List<Hit> hits = new ArrayList<>();
    for (int i = 0; i < journeys.size(); i++) {
      hits.addAll(session(journeys.get(i), starts.get(i)));
    }
    Collections.sort(hits);
    List<String> lines = new ArrayList<>();
    for (Hit hit : hits) {
      lines.add(hit.line());
    }
    Files.write(file, lines);
  }

  static List<Hit> session(String journey, double start) {
    String sid = String.format("%012x", RANDOM.nextLong() & 0xffffffffffffL);
    String ip = (RANDOM.nextBoolean() ? "203.0.113." : "198.51.100.") + (1 + RANDOM.nextInt(254));
    boolean web = journey.equals("webBuy") || (!journey.equals("appBuy") && RANDOM.nextInt(3) == 0);
    String agent = web ? WEB_AGENT : APP_AGENTS[RANDOM.nextInt(2)];
    List<String[]> steps = new ArrayList<>(); // {method, path}
    switch (journey) {
      case "browse":
        steps.add(get("/api/products?page=0&size=20"));
        for (int i = 0; i < 6; i++) steps.add(get("/api/products/" + product()));
        break;
      case "search":
        for (int s = 0; s < 2; s++) {
          steps.add(get("/api/products?q=" + term()));
          for (int i = 0; i < 3; i++) steps.add(get("/api/products/" + product()));
        }
        break;
      case "appBuy":
        steps.add(new String[] {"POST", "/api/auth/login"});
        steps.add(get("/api/products?q=" + term()));
        for (int i = 0; i < 3; i++) steps.add(get("/api/products/" + product()));
        steps.add(new String[] {"POST", "/api/cart/items"});
        steps.add(get("/api/products?q=" + term()));
        for (int i = 0; i < 2; i++) steps.add(get("/api/products/" + product()));
        steps.add(new String[] {"POST", "/api/cart/items"});
        steps.add(new String[] {"POST", "/api/checkout"});
        steps.add(get("/api/orders/" + (100000 + RANDOM.nextInt(900000))));
        break;
      default: // webBuy: the server-rendered shop, form login and CSRF-protected forms
        steps.add(get("/shop/login"));
        steps.add(new String[] {"POST", "/shop/login"});
        steps.add(get("/shop/products"));
        steps.add(get("/shop/products?q=" + term()));
        steps.add(new String[] {"POST", "/shop/cart/add"});
        steps.add(get("/shop/cart"));
        steps.add(get("/shop/products?q=" + term()));
        steps.add(get("/shop/products?q=" + term()));
        steps.add(new String[] {"POST", "/shop/cart/add"});
        steps.add(get("/shop/cart"));
        steps.add(get("/shop/checkout"));
        steps.add(new String[] {"POST", "/shop/checkout"});
    }

    List<Hit> hits = new ArrayList<>();
    double at = start;
    boolean afterRedirect = false;
    for (int i = 0; i < steps.size(); i++) {
      String method = steps.get(i)[0];
      String path = steps.get(i)[1];
      if (i > 0) {
        // A browser follows a redirect at once; anything else is a person reading (think time)
        at += afterRedirect ? 0.01 + RANDOM.nextDouble() * 0.05 : think();
      }
      int status = 200;
      if (method.equals("POST") && (path.equals("/shop/login") || path.equals("/shop/cart/add"))) {
        status = 302;
      } else if (path.equals("/api/checkout")) {
        status = 201;
      } else if (path.startsWith("/api/products/") && RANDOM.nextInt(400) == 0) {
        status = 404; // an old link to a product that is gone
      }
      double seconds = responseSeconds(method, path);
      hits.add(new Hit(at, ip, method, path, status, bytes(path, status), seconds, agent, sid));
      at += seconds;
      afterRedirect = status == 302;
    }
    return hits;
  }

  // Reading time between two pages: log-normal, median about 12.5 s, mean about 15 s, from 2 to 90 s
  static double think() {
    double t = Math.exp(Math.log(12.5) + 0.65 * RANDOM.nextGaussian());
    return Math.max(2.0, Math.min(90.0, t));
  }

  // Server time in seconds per kind of request, log-normal around today's typical values
  static double responseSeconds(String method, String path) {
    double median;
    if (path.equals("/api/auth/login") || (method.equals("POST") && path.equals("/shop/login"))) {
      median = 0.110; // BCrypt password check
    } else if (path.equals("/api/checkout") || (method.equals("POST") && path.equals("/shop/checkout"))) {
      median = 0.060;
    } else if (path.contains("?q=") || path.startsWith("/api/products?") || path.startsWith("/shop/products")) {
      median = 0.035;
    } else if (method.equals("POST")) {
      median = 0.025;
    } else {
      median = 0.012;
    }
    return median * Math.exp(0.35 * RANDOM.nextGaussian());
  }

  static int bytes(String path, int status) {
    if (status == 302) return 0;
    if (status == 404) return 96;
    if (path.startsWith("/shop/")) return 2400 + RANDOM.nextInt(3000);
    if (path.contains("?")) return 3800 + RANDOM.nextInt(800);
    return 250 + RANDOM.nextInt(150);
  }

  static String[] get(String path) {
    return new String[] {"GET", path};
  }

  static int product() {
    return 1 + RANDOM.nextInt(500);
  }

  static String term() {
    return TERMS[RANDOM.nextInt(TERMS.length)];
  }

  static void add(List<String> list, String value, int times) {
    for (int i = 0; i < times; i++) list.add(value);
  }
}
