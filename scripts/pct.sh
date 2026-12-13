#!/usr/bin/env bash
# Lecture 15.3: a percentile computed from your own raw samples (exact, nearest-rank method).
# Usage: scripts/pct.sh target/raw-samples.csv 95 ["Search products"]
# Columns of the CSV: timestamp,request,status,result,responseTimeMs. Read-only.
FILE=${1:-target/raw-samples.csv}
P=${2:-95}
REQ=${3:-}
awk -F, -v req="$REQ" 'NR > 1 && (req == "" || $2 == req) { print $5 }' "$FILE" | sort -n |
  awk -v p="$P" '{ v[NR] = $1 } END {
    if (NR == 0) { print "no samples"; exit 1 }
    i = int(p / 100 * NR); if (i < p / 100 * NR) i++; if (i < 1) i = 1
    printf "p%s = %s ms (sample %d of %d)\n", p, v[i], i, NR }'
