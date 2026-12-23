-- A stand-in for ShopLite's user table (ShopLite keeps its own H2 database in memory,
-- so another JVM can't reach it). Same table, same usernames, no real password hashes.
CREATE TABLE IF NOT EXISTS app_user (
  id            BIGINT PRIMARY KEY,
  username      VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL
);

-- user0001 .. user2000, like ShopLite's seed
MERGE INTO app_user (id, username, password_hash)
  SELECT x, 'user' || LPAD(CAST(x AS VARCHAR), 4, '0'), 'not-a-real-hash'
  FROM SYSTEM_RANGE(1, 2000);
