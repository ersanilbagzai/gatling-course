#!/usr/bin/env bash
# Waits until the last test account can log in: then all test data is loaded.
URL=${SHOPLITE_URL:-http://localhost:8080}
for i in $(seq 1 120); do
  code=$(curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -d '{"username":"user2000","password":"shoplite"}' "$URL/api/auth/login")
  [ "$code" = "200" ] && echo ready && exit 0
  sleep 1
done
echo "ShopLite did not start"; exit 1
