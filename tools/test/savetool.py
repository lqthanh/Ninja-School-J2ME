"""savetool.py <SaveGame.java> <in.sav> (<out.sav> [Name=value ...] | --show)
Edit a Ninja School save record ("ninjasave": 500 big-endian ints) by field name.
Field order is read from SaveGame.save(); loops over WorldMap.visited (19) and
Inventory.potionCounts (6) become WorldMap.visited[i] / Inventory.potionCounts[i]."""
import re, struct, sys
LOOPS = {'WorldMap.visited': 19, 'Inventory.potionCounts': 6}
def layout(src):
    body = src[src.index('public static void save()'):]
    body = body[:body.index('data[index++] = Motorbikes.count;')]
    names = {}; idx = 0
    for l in body.split('\n'):
        m = re.search(r'data\[(\d+)\] = ([\w.]+)', l)
        if m: names[m.group(2)] = int(m.group(1)); idx = int(m.group(1)) + 1; continue
        m = re.search(r'i < ([\w.]+)\.length', l)
        if m: loop = m.group(1); continue
        m = re.search(r'index = putInts\(data, index, ([\w.]+)\)', l)
        if m:
            for k in range(LOOPS[m.group(1)]): names['%s[%d]' % (m.group(1), k)] = idx; idx += 1
            continue
        m = re.search(r'data\[index\+\+\] = ([\w.]+)(\[i\])?', l)
        if m:
            if m.group(2):
                for k in range(LOOPS[loop]): names['%s[%d]' % (loop, k)] = idx; idx += 1
            else: names[m.group(1)] = idx; idx += 1
    return names
src = open(sys.argv[1], encoding='utf-8').read(); names = layout(src)
raw = open(sys.argv[2], 'rb').read(); n = len(raw) // 4
data = list(struct.unpack('>%di' % n, raw[:n * 4]))
if sys.argv[3] == '--show':
    for k, i in sorted(names.items(), key=lambda x: x[1]): print(i, k, data[i])
    sys.exit()
for kv in sys.argv[4:]:
    k, v = kv.split('='); v = {'true': 1, 'false': 0}.get(v, v)
    assert k in names, k; data[names[k]] = int(v)
open(sys.argv[3], 'wb').write(struct.pack('>%di' % n, *data) + raw[n * 4:])
