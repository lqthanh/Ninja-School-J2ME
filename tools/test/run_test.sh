#!/bin/bash
# run_test.sh <build-dir> <scenario.txt> <outdir> [display-num] [frameMs]
# Runs one scenario in MicroEmulator on a private Xvfb display with a fresh RMS (HOME),
# prints the FAIL / END lines of <outdir>/log.txt. frameMs 0 = run as fast as possible.
# Needs: Xvfb, java, NS_EMU = path of microemulator-2.0.4.jar; ImageMagick only for "shot".
# NS_SCREEN=WxH runs a resizable device with that screen size (default: the emulator's default device).
T=$(cd "$(dirname "$0")" && pwd)
EMU=${NS_EMU:?set NS_EMU to microemulator-2.0.4.jar}
B=$(cd "$1" && pwd); SC=$(readlink -f "$2"); O=$3; D=${4:-80}; MS=${5:-0}
rm -rf "$O"; mkdir -p "$O/home"; O=$(cd "$O" && pwd)
export DISPLAY=:$D
# a stale lock from a killed run blocks the display number
if [ -e "/tmp/.X$D-lock" ] && ! kill -0 "$(tr -d ' ' < "/tmp/.X$D-lock")" 2>/dev/null; then
  rm -f "/tmp/.X$D-lock" "/tmp/.X11-unix/X$D"
fi
Xvfb ":$D" -screen 0 400x500x24 >/dev/null 2>&1 & XP=$!
for i in $(seq 50); do [ -e "/tmp/.X11-unix/X$D" ] && break; sleep 0.2; done
cd "$O"
DEVICE=""
if [ -n "$NS_SCREEN" ]; then DEVICE="--resizableDevice ${NS_SCREEN%x*} ${NS_SCREEN#*x}"; fi
# NS_TIMEOUT_MS: wall-clock limit of the run (default 300000 = 5 minutes)
TMS=${NS_TIMEOUT_MS:-300000}
timeout $((TMS / 1000 + 300)) java -Duser.home="$O/home" -Dtest.script="$SC" -Dtest.out="$O" -Dtest.root="$T" \
  -Dtest.classes="$B/classes.txt" -Dtest.frameMs="$MS" -Dtest.timeoutMs="$TMS" \
  -cp "$EMU:$B/test.jar" org.microemu.app.Main $DEVICE Midlet > "$O/emu.log" 2>&1
kill $XP 2>/dev/null
grep -E "FAIL|END" "$O/log.txt" 2>/dev/null || { echo "NO LOG"; grep -v "^Picked" "$O/emu.log" | tail -20; }
