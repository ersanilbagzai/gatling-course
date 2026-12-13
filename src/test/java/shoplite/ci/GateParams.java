package shoplite.ci;

/** Lecture 16.2: the gate's knobs. A -D property wins, then an environment variable, then the default. */
public final class GateParams {

  private GateParams() {}

  // -Drate=1.5 or GATE_RATE=1.5 : checkout shoppers arriving per second (default 1.5, our SLO load)
  public static final double RATE = Double.parseDouble(read("rate", "GATE_RATE", "1.5"));

  // -Dduration=30 or GATE_DURATION=30 : seconds of load (default 30)
  public static final int DURATION = Integer.parseInt(read("duration", "GATE_DURATION", "30"));

  static String read(String property, String envVar, String defaultValue) {
    String value = System.getProperty(property);
    if (value == null || value.isBlank()) {
      value = System.getenv(envVar);
    }
    return value == null || value.isBlank() ? defaultValue : value.trim();
  }
}
