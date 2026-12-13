package shoplite.config;

/** Every knob of the suite in one place. Read once, from -D system properties. */
public final class Settings {

  private Settings() {}

  // -Dusers=3 : how many virtual users arrive at once (default 1)
  public static final int USERS = Integer.getInteger("users", 1);

  // -Dshoppers=1000 : how many unique shoppers lecture 8.7 sends, one account each (default 10, ShopLite has 2,000)
  public static final int SHOPPERS = Integer.getInteger("shoppers", 10);

  // -DsearchTerm=bag : what every shopper searches for (default shoe)
  public static final String SEARCH_TERM = System.getProperty("searchTerm", "shoe");

  // -Dpassword=... : the seed password of every ShopLite account (default shoplite)
  public static final String PASSWORD = System.getProperty("password", "shoplite");

  // -DnoPauses=true : switch every pause off, for a quick smoke run (default false)
  public static final boolean NO_PAUSES = Boolean.getBoolean("noPauses");

  // -DtestRun=nightly-42 : a label sent as X-Test-Run on every request of lecture 9.1 (default local)
  public static final String TEST_RUN = System.getProperty("testRun", "local");

  // SHOPLITE_TOKEN environment variable : a ready-made access token for lecture 9.1. Never commit a token
  public static final String API_TOKEN = System.getenv().getOrDefault("SHOPLITE_TOKEN", "");

  // -DrefreshBefore=60 : refresh a JWT when it has fewer seconds left than this (default 60, lecture 9.2)
  public static final int REFRESH_BEFORE = Integer.getInteger("refreshBefore", 60);

  // -DarrivalRate=5 : open model, new users arriving per second (default 5, lecture 11.1). Fractions allowed
  public static final double ARRIVAL_RATE = Double.parseDouble(System.getProperty("arrivalRate", "5"));

  // -DpeakRate=10 : open model, arrivals per second at the top of a ramp (default 10, lecture 11.1)
  public static final double PEAK_RATE = Double.parseDouble(System.getProperty("peakRate", "10"));

  // -DrampSeconds=20 : how long a ramp lasts, in seconds (default 20, lecture 11.1)
  public static final int RAMP_SECONDS = Integer.getInteger("rampSeconds", 20);

  // -Dconcurrent=10 : closed model, how many users are inside at any instant (default 10, lecture 11.2)
  public static final int CONCURRENT = Integer.getInteger("concurrent", 10);

  // -DholdSeconds=20 : how long the load holds at its level, in seconds (default 20, lectures 11.2 and 11.4)
  public static final int HOLD_SECONDS = Integer.getInteger("holdSeconds", 20);

  // -DstepRate=2 : stairs, users per second added at each level (default 2, lecture 11.3)
  public static final double STEP_RATE = Double.parseDouble(System.getProperty("stepRate", "2"));

  // -Dlevels=4 : stairs, how many levels (default 4, lecture 11.3)
  public static final int LEVELS = Integer.getInteger("levels", 4);

  // -DlevelSeconds=8 : stairs, how long each level lasts, in seconds (default 8, lecture 11.3)
  public static final int LEVEL_SECONDS = Integer.getInteger("levelSeconds", 8);

  // -DpeakUsers=100 : spike, how many users stressPeakUsers bunches into 20 s (default 100, lecture 11.3)
  public static final int PEAK_USERS = Integer.getInteger("peakUsers", 100);

  // -Dshape=spike : which shape lecture 11.3 runs: stairs or spike (default stairs)
  public static final String SHAPE = System.getProperty("shape", "stairs");

  // -DmaxRps=10 : throttle, the ceiling in requests per second (default 10, lecture 11.4). Whole numbers only
  public static final int MAX_RPS = Integer.getInteger("maxRps", 10);

  // -Dworkers=5 : looping users that feed the throttle (default 5, lecture 11.4)
  public static final int WORKERS = Integer.getInteger("workers", 5);
}
