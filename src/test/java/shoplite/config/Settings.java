package shoplite.config;

/** Every setting of the suite in one place, read once from the command line. */
public final class Settings {

  // -Dusers=3 : how many virtual users arrive at once (default 1)
  public static final int USERS = Integer.getInteger("users", 1);

  // -DsearchTerm=bag : what every shopper searches for (default shoe)
  public static final String SEARCH_TERM = System.getProperty("searchTerm", "shoe");
}
