package shoplite.config

/** Every knob of the suite in one place. Read once, from -D system properties. */
object Settings {

    // -Dusers=3 : how many virtual users arrive at once (default 1)
    val USERS: Int = Integer.getInteger("users", 1)

    // -DsearchTerm=bag : what every shopper searches for (default shoe)
    val SEARCH_TERM: String = System.getProperty("searchTerm", "shoe")

    // -Dpassword=... : the seed password of every ShopLite account (default shoplite)
    val PASSWORD: String = System.getProperty("password", "shoplite")
}
