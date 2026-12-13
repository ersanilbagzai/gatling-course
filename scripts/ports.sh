#!/usr/bin/env bash
# Lecture 14.4: count how many local ports are stuck in TIME_WAIT towards one server port.
# Usage: scripts/ports.sh [port] [seconds]   e.g. scripts/ports.sh 8080 1 (once), scripts/ports.sh 8080 40 (every 5 s)
# Read-only: it only runs netstat and sysctl. macOS and Linux.
PORT=${1:-8080}
SECONDS_TO_WATCH=${2:-40}
if [ "$(uname)" = "Darwin" ]; then
  FIRST=$(sysctl -n net.inet.ip.portrange.first); LAST=$(sysctl -n net.inet.ip.portrange.last)
else
  read -r FIRST LAST < /proc/sys/net/ipv4/ip_local_port_range
fi
RANGE=$((LAST - FIRST + 1))
echo "Ephemeral ports: $FIRST-$LAST ($RANGE ports)"
for ((i = 0; i < SECONDS_TO_WATCH; i += 5)); do
  TW=$(netstat -an 2>/dev/null | awk -v p="[.:]$PORT\$" '$5 ~ p && ($6 == "TIME_WAIT" || $6 == "TIME-WAIT")' | wc -l | tr -d ' ')
  echo "$(date +%T)  TIME_WAIT to port $PORT: $TW  ($((TW * 100 / RANGE))% of the range)"
  if [ $((i + 5)) -lt "$SECONDS_TO_WATCH" ]; then sleep 5; fi
done
