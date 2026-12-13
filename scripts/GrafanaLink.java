import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Lecture 15.4: print the Grafana link that shows exactly the time window of one Gatling run.
 * Usage: java scripts/GrafanaLink.java target/gatling/reporttoursimulation-20261214101500123
 * The folder name ends with the run's start time in UTC; simulation.log is last written when the run ends.
 */
public class GrafanaLink {
  public static void main(String[] args) throws Exception {
    Path folder = Path.of(args[0]);
    String name = folder.getFileName().toString();
    String stamp = name.substring(name.lastIndexOf('-') + 1);           // e.g. 20261214101500123
    long start = LocalDateTime.parse(stamp, DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
        .toInstant(ZoneOffset.UTC).toEpochMilli();
    long end = Files.getLastModifiedTime(folder.resolve("simulation.log")).toMillis();
    long margin = 30_000;                                                // 30 s before and after
    System.out.println("Run: " + java.time.Instant.ofEpochMilli(start) + " to " + java.time.Instant.ofEpochMilli(end)
        + " (" + (end - start) / 1000 + " s)");
    System.out.println("http://localhost:3000/d/shoplite-red-use?orgId=1&from=" + (start - margin)
        + "&to=" + (end + margin) + "&timezone=utc");
  }
}
