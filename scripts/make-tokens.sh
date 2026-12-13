#!/usr/bin/env bash
# Logs in COUNT ShopLite accounts, starting at FIRST, and writes target/tokens.csv (username,token).
# Tokens live 15 minutes: run it right before the test. Usage: scripts/make-tokens.sh 2 101
set -euo pipefail
count=${1:-2}
first=${2:-101}
base=${BASE_URL:-http://localhost:8080}

mkdir -p target
echo "username,token" > target/tokens.csv
for i in $(seq "$first" $((first + count - 1))); do
  user=$(printf "user%04d" "$i")
  token=$(curl -sf -X POST "$base/api/auth/login" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$user\",\"password\":\"shoplite\"}" | jq -r .accessToken)
  echo "$user,$token" >> target/tokens.csv
done
echo "Wrote $count tokens to target/tokens.csv"
