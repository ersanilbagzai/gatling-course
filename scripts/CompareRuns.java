import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lecture 15.6: compares two Gatling HTML reports, request by request.
 * Usage: java scripts/CompareRuns.java <baseline report folder> <new report folder>
 * It reads the Stats table in each index.html. That HTML is not a stable API:
 * checked on Gatling 3.16.1 only.
 */
public class CompareRuns {

  // One row of the Stats table: the request name, then 13 cells (Total ... Std Dev)
  static final Pattern ROW = Pattern.compile(
      "class=\"ellipsed-name\">([^<]+)</span>(.*?)</tr>", Pattern.DOTALL);
  static final Pattern CELL = Pattern.compile("<td class=\"value [a-z]+ col-(\\d+)\">([^<]*)</td>");
  static final Pattern DESCRIPTION = Pattern.compile(
      "Description: </span>\\s*<span>([^<]*)</span>");

  // Column numbers in the Stats table
  static final int TOTAL = 2, KO = 4, P95 = 10, P99 = 11;

  public static void main(String[] args) throws Exception {
    String base = Files.readString(Path.of(args[0], "index.html"));
    String next = Files.readString(Path.of(args[1], "index.html"));
    System.out.println("Baseline: " + args[0] + "  (" + description(base) + ")");
    System.out.println("New run : " + args[1] + "  (" + description(next) + ")");
    System.out.printf("%-18s %8s %8s %8s %8s %8s %8s  %s%n",
        "Request", "count A", "count B", "p95 A", "p95 B", "p99 A", "p99 B", "verdict");

    Map<String, double[]> a = rows(base), b = rows(next);
    for (String name : a.keySet()) {
      double[] x = a.get(name), y = b.get(name);
      if (y == null) {
        System.out.printf("%-18s missing in the new run%n", name);
        continue;
      }
      // Slower = p95 up by more than 20% and by more than 5 ms; errors = any new KO
      String verdict = y[KO] > x[KO] ? "MORE ERRORS"
          : y[P95] > x[P95] * 1.2 && y[P95] - x[P95] > 5 ? "SLOWER"
          : y[P95] < x[P95] * 0.8 && x[P95] - y[P95] > 5 ? "faster" : "same";
      System.out.printf("%-18s %8.0f %8.0f %8.0f %8.0f %8.0f %8.0f  %s%n",
          name, x[TOTAL], y[TOTAL], x[P95], y[P95], x[P99], y[P99], verdict);
    }
  }

  static String description(String html) {
    Matcher m = DESCRIPTION.matcher(html);
    return m.find() ? m.group(1).replace("&mdash;", "no description") : "no description";
  }

  static Map<String, double[]> rows(String html) {
    Map<String, double[]> rows = new LinkedHashMap<>();
    Matcher row = ROW.matcher(html);
    while (row.find()) {
      double[] cells = new double[15];
      Matcher cell = CELL.matcher(row.group(2));
      while (cell.find()) {
        String value = cell.group(2).replace(",", "").trim();
        cells[Integer.parseInt(cell.group(1))] = value.equals("-") ? 0 : Double.parseDouble(value);
      }
      rows.putIfAbsent(row.group(1).trim(), cells);
    }
    return rows;
  }
}
