#!/bin/bash
# regress.sh <build-A> <build-B> <tag> [scenario...]
# Runs the regression scenarios (default: scenarios/regression/*.txt) on two builds and
# compares the per-frame state traces. "ALL SAME" = no behaviour change.
T=$(cd "$(dirname "$0")" && pwd)
A=$1; B=$2; TAG=$3; shift 3
SC=${*:-$T/scenarios/regression/*.txt}
OUT=${NS_TEST_OUT:-$T/out}
mkdir -p "$OUT"
DBASE=90 "$T/run_all.sh" "$A" "$OUT/$TAG-A" $SC > "$OUT/$TAG-A.sum" 2>&1 &
DBASE=95 "$T/run_all.sh" "$B" "$OUT/$TAG-B" $SC > "$OUT/$TAG-B.sum" 2>&1 &
wait
python3 "$T/tracediff.py" "$OUT/$TAG-A" "$OUT/$TAG-B" $SC
