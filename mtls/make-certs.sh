#!/usr/bin/env bash
# Lecture 9.5: make every key and certificate the mTLS demo needs, with the JDK's keytool only.
# Writes files into this folder and src/test/resources/keys. Touches nothing else (no system keychain).
set -euo pipefail
cd "$(dirname "$0")"
PASS=changeit
USERS=${1:-3}
KEYS=../src/test/resources/keys
mkdir -p "$KEYS"
rm -f server.p12 server-trust.p12 "$KEYS/clients.p12" ./*.cer

# 1. The server's own key and certificate (CN=localhost)
keytool -genkeypair -alias server -keyalg RSA -keysize 2048 -validity 30 \
  -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1" \
  -keystore server.p12 -storetype PKCS12 -storepass "$PASS"

# 2. One key per virtual user, all in ONE PKCS#12 file. Aliases user0001, user0002 ...
#    Zero-padded, so alphabetical order = user order
for i in $(seq 1 "$USERS"); do
  alias=$(printf "user%04d" "$i")
  keytool -genkeypair -alias "$alias" -keyalg RSA -keysize 2048 -validity 30 \
    -dname "CN=$alias" -keystore "$KEYS/clients.p12" -storetype PKCS12 -storepass "$PASS"
  # 3. The server trusts exactly these client certificates
  keytool -exportcert -alias "$alias" -keystore "$KEYS/clients.p12" -storepass "$PASS" -file "$alias.cer"
  keytool -importcert -noprompt -alias "$alias" -file "$alias.cer" \
    -keystore server-trust.p12 -storetype PKCS12 -storepass "$PASS"
done
rm -f ./*.cer
keytool -list -keystore "$KEYS/clients.p12" -storepass "$PASS" | grep PrivateKeyEntry
