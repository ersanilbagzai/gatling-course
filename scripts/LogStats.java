import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Capstone (lecture 19.2): turns the brief's production data into workload-model numbers.
 * Reads the hourly CSV and the 1% peak-hour access log sample, groups requests into sessions
 * (by sid), names each session's journey, and prints arrivals, mix, think time and response times.
 * Usage: java scripts/LogStats.java capstone/data 100
 *        (100 = the sample is 1 in 100 sessions)
 */
public class LogStats {

  static final Pattern LINE = Pattern.compile(
      "^\\S+ \\S+ \\S+ \\[([^\\]]+)\\] \"(\\S+) (\\S+) [^\"]*\" (\\d{3}) \\d+ \"[^\"]*\" \"[^\"]*\" rt=([0-9.]+) sid=(\\w+)$");
  static final DateTimeFormatter TIME =
      DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss.SSS Z", Locale.ENGLISH);

  static final class Request {
    double at; String method; String path; int status; double seconds;
  }

  public static void main(String[] args) throws Exception {
    Path dir = Path.of(args.length > 0 ? args[0] : "capstone/data");
    int sampleFactor = args.length > 1 ? Integer.parseInt(args[1]) : 100;

    // 1. The day: peak hour, average hour, peak-to-average factor
    List<String> hourly = Files.readAllLines(dir.resolve("hourly-sessions.csv"));
    long day = 0, peak = 0, peakOrders = 0;
    String peakHour = "";
    for (String row : hourly.subList(1, hourly.size())) {
      String[] cells = row.split(",");
      long sessions = Long.parseLong(cells[1]);
      day += sessions;
      if (sessions > peak) {
        peak = sessions; peakHour = cells[0]; peakOrders = Long.parseLong(cells[2]);
      }
    }
    System.out.printf(Locale.ROOT, "Day: %,d sessions, average hour %,.0f, peak hour %s with %,d sessions and %,d orders%n",
        day, day / 24.0, peakHour, peak, peakOrders);
    System.out.printf(Locale.ROOT, "Peak-to-average factor: %.1f%n%n", peak / (day / 24.0));

    // 2. The peak-hour sample, grouped into sessions
    Map<String, List<Request>> sessions = new LinkedHashMap<>();
    int lines = 0;
    for (String line : Files.readAllLines(dir.resolve("access-peak-hour-sample.log"))) {
      Matcher m = LINE.matcher(line);
      if (!m.matches()) {
        System.out.println("Skipped (format): " + line);
        continue;
      }
      lines++;
      Request r = new Request();
      r.at = OffsetDateTime.parse(m.group(1), TIME).toInstant().toEpochMilli() / 1000.0;
      r.method = m.group(2);
      r.path = m.group(3);
      r.status = Integer.parseInt(m.group(4));
      r.seconds = Double.parseDouble(m.group(5));
      sessions.computeIfAbsent(m.group(6), k -> new ArrayList<>()).add(r);
    }
    int n = sessions.size();
    System.out.printf(Locale.ROOT, "Sample: %,d requests in %,d sessions (1 in %d)%n", lines, n, sampleFactor);
    System.out.printf(Locale.ROOT, "Arrivals: %,d x %d = %,d sessions in the hour = %.1f sessions/s%n%n",
        n, sampleFactor, n * sampleFactor, n * sampleFactor / 3600.0);

    // 3. Journey mix, requests per session, think time, session length
    Map<String, int[]> mix = new LinkedHashMap<>();
    for (String j : List.of("Browse", "Search", "App buy", "Web buy")) mix.put(j, new int[2]);
    List<Double> thinks = new ArrayList<>();
    List<Double> redirects = new ArrayList<>();
    List<Double> lengths = new ArrayList<>();
    Map<String, List<Double>> times = new TreeMap<>();
    Map<String, int[]> errors = new TreeMap<>();
    for (List<Request> s : sessions.values()) {
      String journey = journey(s);
      mix.get(journey)[0]++;
      mix.get(journey)[1] += s.size();
      lengths.add(s.get(s.size() - 1).at - s.get(0).at);
      for (int i = 0; i < s.size(); i++) {
        Request r = s.get(i);
        if (i > 0) {
          Request before = s.get(i - 1);
          double gap = r.at - (before.at + before.seconds);
          (before.status == 302 ? redirects : thinks).add(gap);
        }
        String endpoint = r.method + " " + endpoint(r.path);
        times.computeIfAbsent(endpoint, k -> new ArrayList<>()).add(r.seconds * 1000);
        int[] e = errors.computeIfAbsent(endpoint, k -> new int[2]);
        e[0]++;
        if (r.status >= 400) e[1]++;
      }
    }
    System.out.println("Journey mix (share of sessions, requests per session, sessions/s at peak):");
    int allRequests = 0;
    for (Map.Entry<String, int[]> e : mix.entrySet()) {
      int count = e.getValue()[0];
      allRequests += e.getValue()[1];
      System.out.printf(Locale.ROOT, "  %-8s %4d  %5.1f%%  %4.1f requests  %4.2f/s%n", e.getKey(), count,
          100.0 * count / n, (double) e.getValue()[1] / count, count * sampleFactor / 3600.0);
    }
    double perSession = (double) allRequests / n;
    System.out.printf(Locale.ROOT, "  All      %4d  requests per session %.1f -> %.0f requests/s at peak%n%n",
        n, perSession, perSession * n * sampleFactor / 3600.0);

    System.out.printf(Locale.ROOT, "Think time (gaps after a page, redirects left out): %,d gaps, mean %.1f s, median %.1f s, p90 %.1f s%n",
        thinks.size(), mean(thinks), pct(thinks, 50), pct(thinks, 90));
    System.out.printf(Locale.ROOT, "Redirect follow-ups (not think time): %,d gaps, mean %.3f s%n",
        redirects.size(), mean(redirects));
    System.out.printf(Locale.ROOT, "Session length, first to last request: mean %.0f s, median %.0f s, p90 %.0f s%n",
        mean(lengths), pct(lengths, 50), pct(lengths, 90));
    System.out.println();

    System.out.println("Response time today, per endpoint (ms): count, p50, p95, max, errors");
    for (Map.Entry<String, List<Double>> e : times.entrySet()) {
      int[] err = errors.get(e.getKey());
      System.out.printf(Locale.ROOT, "  %-26s %5d %6.0f %6.0f %6.0f  %d (%.1f%%)%n", e.getKey(), e.getValue().size(),
          pct(e.getValue(), 50), pct(e.getValue(), 95), pct(e.getValue(), 100), err[1], 100.0 * err[1] / err[0]);
    }
  }

  static String journey(List<Request> s) {
    boolean search = false;
    for (Request r : s) {
      if (r.method.equals("POST") && r.path.equals("/shop/checkout")) return "Web buy";
      if (r.method.equals("POST") && r.path.equals("/api/checkout")) return "App buy";
      if (r.path.contains("?q=")) search = true;
    }
    return search ? "Search" : "Browse";
  }

  // /api/products/42 -> /api/products/{id}; /api/products?q=bag -> /api/products?q=
  static String endpoint(String path) {
    String p = path.replaceAll("/\\d+", "/{id}");
    if (p.contains("?q=")) return p.substring(0, p.indexOf("?q=") + 3);
    int q = p.indexOf('?');
    return q < 0 ? p : p.substring(0, q) + "?page";
  }

  static double mean(List<Double> values) {
    return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
  }

  static double pct(List<Double> values, double p) {
    List<Double> sorted = new ArrayList<>(values);
    Collections.sort(sorted);
    int index = (int) Math.ceil(p / 100.0 * sorted.size()) - 1;
    return sorted.get(Math.max(0, Math.min(sorted.size() - 1, index)));
  }
}
