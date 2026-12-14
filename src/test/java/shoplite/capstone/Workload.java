package shoplite.capstone;

import java.time.Duration;

/**
 * Capstone (lecture 19.2): the Black Friday workload model, from capstone/data.
 * Production numbers first, then how the course lab scales them down (one pod's share, faster readers).
 */
public final class Workload {

  private Workload() {}

  // Production, peak hour 18:00-19:00 (java scripts/LogStats.java capstone/data 100)
  public static final double PROD_SESSIONS_PER_SEC = 10.0; // 36,000 sessions / 3,600 s
  public static final double PROD_THINK_SECONDS = 15.3;    // mean gap between pages, redirects left out
  public static final int PROD_PODS = 10;                  // ShopLite pods behind the load balancer

  // Journey mix: share of new sessions (60 + 25 + 10 + 5 = 100)
  public static final double BROWSE = 0.60;
  public static final double SEARCH = 0.25;
  public static final double APP_BUY = 0.10; // mobile app: JWT login, API checkout
  public static final double WEB_BUY = 0.05; // web site: form login, CSRF-protected checkout

  // The lab: ONE pod of the same size gets one pod's share of the traffic (1/10)
  public static final double POD_SESSIONS_PER_SEC = PROD_SESSIONS_PER_SEC / PROD_PODS; // 1.0

  // Readers 30 times faster than real people, so the lab stays under ~30 users at once.
  // Requests per second per pod stay the same; only idle users in between are fewer
  public static final int TIME_SCALE = 30;
  public static final Duration THINK_MIN = Duration.ofMillis(250); // uniform 0.25-0.75 s, mean 0.5 s
  public static final Duration THINK_MAX = Duration.ofMillis(750); // = 15.3 s / 30

  // -Dprofile=debug|smoke|load|stress|soak (default debug: one user per journey)
  public static final String PROFILE = System.getProperty("profile", "debug");

  // -Dmultiplier=5 : times normal peak traffic (default 1 for smoke, 5 for the others = Black Friday)
  public static final double MULTIPLIER = Double.parseDouble(
      System.getProperty("multiplier", PROFILE.equals("smoke") ? "1" : "5"));

  // -Dduration=40 : seconds at full load (default 30 for smoke, 40 for load, 55 for soak)
  public static final int DURATION = Integer.getInteger("duration",
      PROFILE.equals("smoke") ? 30 : PROFILE.equals("soak") ? 55 : 40);

  /** New sessions per second for one journey in the lab, at the chosen multiplier. */
  public static double rate(double share) {
    return POD_SESSIONS_PER_SEC * MULTIPLIER * share;
  }
}
