"""tracediff.py <out-A> <out-B> <scenario...> : compare logs, per-frame traces and state dumps of two runs."""
import sys, os


def read(p):
    return open(p).read() if os.path.exists(p) else ''

def dump(p):
    """state dump -> {field: value}"""
    r = {}
    for l in read(p).splitlines():
        if ' = ' in l:
            k, v = l.split(' = ', 1); r[k] = v
    return r


def common(fa, fb):
    """fields present in both dumps whose values differ"""
    return [(k, fa[k], fb[k]) for k in sorted(fa.keys() & fb.keys()) if fa[k] != fb[k]]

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
    # a field that exists in only one build (added / removed) is reported, not counted as a difference
    only = set()
    for d in dumps:
        fa, fb = dump(f'{a}/{n}/{d}'), dump(f'{b}/{n}/{d}')
        only |= {'-' + k for k in fa.keys() - fb.keys()} | {'+' + k for k in fb.keys() - fa.keys()}
    dd = [d for d in dumps if common(dump(f'{a}/{n}/{d}'), dump(f'{b}/{n}/{d}'))]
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
    if only:
        print('    fields only in one build (ignored):', ' '.join(sorted(only)))
    for d in dd:
        diff = common(dump(f'{a}/{n}/{d}'), dump(f'{b}/{n}/{d}'))
        print('   ', d, 'differs:', [f'{k}: {va[:40]} / {vb[:40]}' for k, va, vb in diff][:5])
print('ALL SAME' if ok else 'DIFFERENCES FOUND')
