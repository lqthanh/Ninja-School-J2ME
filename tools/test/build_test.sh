#!/bin/bash
# build_test.sh <git-rev|WORKTREE> <outdir>
# Test jar = game sources at <rev> (or the working tree) + frame-hook patch + harness.
# Needs: javac (JDK 11+), NS_LIB = folder with midpapi20-2.0.4.jar and cldcapi11-2.0.4.jar.
set -euo pipefail
T=$(cd "$(dirname "$0")" && pwd)
REPO=$(cd "$T/../.." && pwd)
LIB=${NS_LIB:?set NS_LIB to the folder holding midpapi20-2.0.4.jar and cldcapi11-2.0.4.jar}
REV=$1; O=$(mkdir -p "$2" && cd "$2" && pwd)
rm -rf "$O/src" "$O/classes"; mkdir -p "$O/src" "$O/classes"
cd "$REPO"
if [ "$REV" = WORKTREE ]; then
  git ls-files -co --exclude-standard | grep -v -E '^(CLAUDE.md|tools/)' | while read -r f; do
    [ -f "$f" ] && mkdir -p "$O/src/$(dirname "$f")" && cp "$f" "$O/src/$f"; done
else
  git archive "$REV" | tar -x -C "$O/src"
  rm -rf "$O/src/tools"
fi
python3 - "$O/src" <<'PY'
import sys
d = sys.argv[1]
def patch(f, old, new):
    """replace the one occurrence of old (or of the alternative spellings in a tuple)"""
    p = d + '/' + f; s = open(p).read()
    olds = old if isinstance(old, tuple) else (old,)
    hits = [o for o in olds if s.count(o) == 1]
    assert hits, (f, old)
    open(p, 'w').write(s.replace(hits[0], new))
patch('GameCanvas.java', 'long frameStart = System.currentTimeMillis();',
      'long frameStart = System.currentTimeMillis();\n            TestHook.frame();')
patch('GameCanvas.java', ('< (long)frameDurationMs)', '< (long) frameDurationMs)'), '< (long) TestHook.frameMs())')
patch('Midlet.java', '(int) System.currentTimeMillis() % 1000', 'TestHook.seed()')
PY
for f in "$T"/harness/*.java.in; do cp "$f" "$O/src/$(basename "$f" .in)"; done
find "$O/src" -name '*.java' > "$O/files.txt"
javac -nowarn -encoding UTF-8 --release 8 -cp "$LIB/midpapi20-2.0.4.jar:$LIB/cldcapi11-2.0.4.jar" \
  -d "$O/classes" @"$O/files.txt" 2>&1 | grep -v -E '^(Note:|Picked up)' || true
(cd "$O/src" && find . -type f ! -name '*.java' | grep -v '^./META-INF' | while read -r f; do
  mkdir -p "$O/classes/$(dirname "$f")"; cp "$f" "$O/classes/$f"; done)
(cd "$O/classes" && find . -name '*.class' | sed 's#^\./##; s#\.class$##; s#/#.#g' | grep -v '\$' \
  | grep -v -E '^(TestHook|GameCanvasAccess|NetPeer)$' | sort > "$O/classes.txt")
(cd "$O/classes" && jar cfm "$O/test.jar" "$O/src/META-INF/MANIFEST.MF" . 2>&1 | grep -v "^Picked up" || true)
echo "built $O/test.jar ($(wc -l < "$O/classes.txt") classes)"
