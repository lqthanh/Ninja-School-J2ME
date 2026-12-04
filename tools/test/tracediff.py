"""tracediff.py <out-A> <out-B> <scenario...> : compare logs, per-frame traces and state dumps of two runs."""
import sys, os


def read(p):
    return open(p).read() if os.path.exists(p) else ''

a, b = sys.argv[1:3]
ok = True
for sc in sys.argv[3:]:
    n = os.path.basename(sc)[:-4]
    la = open(f'{a}/{n}/log.txt').read() if os.path.exists(f'{a}/{n}/log.txt') else 'NO LOG'
    lb = open(f'{b}/{n}/log.txt').read() if os.path.exists(f'{b}/{n}/log.txt') else 'NO LOG'
    ea = [l for l in la.splitlines() if 'END' in l or 'FAIL' in l]
    eb = [l for l in lb.splitlines() if 'END' in l or 'FAIL' in l]
    ta = open(f'{a}/{n}/trace.txt').read().splitlines() if os.path.exists(f'{a}/{n}/trace.txt') else []
    tb = open(f'{b}/{n}/trace.txt').read().splitlines() if os.path.exists(f'{b}/{n}/trace.txt') else []
    first = None
    for x, y in zip(ta, tb):
        if x.split()[:3] != y.split()[:3]:
            first = (x, y); break
    if first is None and len(ta) != len(tb):
        first = (f'len {len(ta)}', f'len {len(tb)}')
    dumps = [d for d in ('end.txt', 'saved.txt', 'loaded.txt') if os.path.exists(f'{a}/{n}/{d}')]
    dd = [d for d in dumps if sorted(read(f'{a}/{n}/{d}').split('\n')) != sorted(read(f'{b}/{n}/{d}').split('\n'))]
    same = first is None and ea == eb and not dd and ta
    ok &= bool(same)
    print(f'{n:18} {"SAME" if same else "DIFF"} frames={len(ta)}/{len(tb)} {ea[-1] if ea else "?"}')
    if not ta:
        print('    no trace')
    if first:
        x, y = first
        fx, fy = dict(p.split(':') for p in x.split()[2:] if ':' in p), dict(p.split(':') for p in y.split()[2:] if ':' in p)
        print('    first diff frame', x.split()[0], 'classes:', [k for k in fx if fx.get(k) != fy.get(k)][:12])
    if ea != eb:
        print('    log A:', ea[:3]); print('    log B:', eb[:3])
    for d in dd:
        A = set(read(f'{a}/{n}/{d}').split('\n')); B = set(read(f'{b}/{n}/{d}').split('\n'))
        print('   ', d, 'A-only:', [l[:100] for l in sorted(A - B)][:5]); print('   ', d, 'B-only:', [l[:100] for l in sorted(B - A)][:5])
print('ALL SAME' if ok else 'DIFFERENCES FOUND')
