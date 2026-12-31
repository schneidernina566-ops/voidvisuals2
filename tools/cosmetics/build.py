"""python3 build.py [module ...] [-s]   builds the cosmetics (and a preview sheet with -s)."""
import sys, importlib, os
import kit
EVERY = ['hats', 'hats2', 'wings', 'wings2', 'back', 'pets', 'pets2', 'face', 'masks2']
names = [a for a in sys.argv[1:] if not a.startswith('-')] or EVERY
for n in names:
    mod = importlib.import_module(n); ms = [f().build() for f in mod.ALL]
    for m in ms: m.save()
    print(n, len(ms), 'cubes', sum(len(m.cubes) for m in ms), 'max', max((len(m.cubes), m.id) for m in ms), 'tex', {m.size for m in ms})
    if '-s' in sys.argv: kit.sheet(ms, f'/tmp/{n}.jpg', **getattr(mod, 'SHEET', {}))
if set(names) >= set(EVERY):
    import json
    index = []
    for n in names:
        for f in importlib.import_module(n).ALL:
            m = f().build(); moving = bool(m.json.get('regions')) or any(a['d'] not in ('swing', 'breath', 'blink') for b in m.json['bones'] for a in b.get('a', [])); index.append(dict(id=m.id, slot=m.slot, name=m.name, animated=moving, **({'new': 1} if n.endswith('2') else {})))
    json.dump(index, open(os.path.join(kit.OUT, 'index.json'), 'w'), indent=0); print('index', len(index), 'animated', sum(i['animated'] for i in index))
