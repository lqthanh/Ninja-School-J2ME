#!/bin/bash
# run_duo.sh <build-dir> <scenario-A> <scenario-B> <outdir> [frameMs]
# Two emulators playing together over a real server (step 2i): machine A in <outdir>/a (display 84),
# machine B in <outdir>/b (display 85), started at the same time. The scenarios wait for each other with
# "signal NAME" / COND "sig~NAME" (files in <outdir>/sync). Machine A starts the server (NS_SV).
# NS_SCREEN_A / NS_SCREEN_B: screen size of each machine (WxH). frameMs: default 40 (like a real phone).
# Afterwards every state hash both machines sent to the server for the same frame is compared
# ("HASH OK n frames" = the two simulations were identical at each of those frames).
T=$(cd "$(dirname "$0")" && pwd)
B=$1; SA=$2; SB=$3; O=$4; MS=${5:-40}
rm -rf "$O"; mkdir -p "$O/sync"; O=$(cd "$O" && pwd)
export NS_DUO="$O/sync"
NS_SCREEN=$NS_SCREEN_A "$T/run_test.sh" "$B" "$SA" "$O/a" 84 "$MS" > "$O/a.txt" 2>&1 & PA=$!
NS_SCREEN=$NS_SCREEN_B "$T/run_test.sh" "$B" "$SB" "$O/b" 85 "$MS" > "$O/b.txt" 2>&1 & PB=$!
wait $PA $PB
echo "== A"; cat "$O/a.txt"
echo "== B"; cat "$O/b.txt"
python3 - "$O/a/hashes.txt" "$O/b/hashes.txt" <<'PY'
import sys
def read(p):
    try:
        return {(l.split()[0], int(l.split()[1])): l.split()[2] for l in open(p) if l.strip()}
    except IOError:
        return {}
a, b = read(sys.argv[1]), read(sys.argv[2])
common = sorted(set(a) & set(b))
bad = [k for k in common if a[k] != b[k]]
for k in bad[:10]:
    print("HASH DIFF port %s frame %d: A=%s B=%s" % (k[0], k[1], a[k], b[k]))
ports = sorted(set(k[0] for k in common))
import glob, os
da, db = os.path.dirname(sys.argv[1]), os.path.dirname(sys.argv[2])
def fields(p):
    return dict(l.rstrip('\n').split(' = ', 1) for l in open(p) if ' = ' in l)
shown = 0
for pa in sorted(glob.glob(da + '/sim_*.txt'), key=lambda p: [int(x) for x in os.path.basename(p)[4:-4].split('_')]):
    pb = os.path.join(db, os.path.basename(pa))
    if not os.path.exists(pb):
        continue
    fa, fb = fields(pa), fields(pb)
    diff = [k for k in sorted(set(fa) | set(fb)) if fa.get(k) != fb.get(k)]
    if diff and shown < 3:
        shown += 1
        print("SIM DIFF %s: %s" % (os.path.basename(pa), "; ".join("%s: %s / %s" % (k, fa.get(k), fb.get(k)) for k in diff[:12])))
print(("HASH OK" if common and not bad else "HASH BAD") + " %d frames compared (ports %s), %d differ" % (len(common), " ".join(ports), len(bad)))
PY
