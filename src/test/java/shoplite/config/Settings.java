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
}
