#!/bin/bash
# run_all.sh <build-dir> <out-root> <scenario...>
# Runs scenarios 4 at a time (displays DBASE..DBASE+3, default 90) and prints one line each.
T=$(cd "$(dirname "$0")" && pwd)
B=$1; R=$2; shift 2
set -- $(for f in "$@"; do readlink -f "$f"; done)
n=0
for sc in "$@"; do
  "$T/run_test.sh" "$B" "$sc" "$R/$(basename "$sc" .txt)" $((${DBASE:-90} + n % 4)) > /dev/null &
  n=$((n + 1)); [ $((n % 4)) = 0 ] && wait
done
wait
for sc in "$@"; do
  name=$(basename "$sc" .txt)
  printf '%-22s %s\n' "$name" "$(grep -h END "$R/$name/log.txt" 2>/dev/null || echo 'NO LOG')"
  grep -h FAIL "$R/$name/log.txt" 2>/dev/null | sed 's/^/        /' | cut -c1-260
done
