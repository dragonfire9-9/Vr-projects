"""Verifies that every translation key the code can produce exists in en_us.json."""
import json, os, re, sys
sys.path.insert(0, os.path.dirname(__file__))
B = os.path.join(os.path.dirname(__file__), '..', 'src', 'main')
lang = json.load(open(os.path.join(B, 'resources/assets/nightmarestorm/lang/en_us.json')))
java = ''
for root, _, files in os.walk(os.path.join(B, 'java')):
    for f in files:
        java += open(os.path.join(root, f)).read()
missing = []
def need(k):
    if k not in lang: missing.append(k)
for k in set(re.findall(r'"((?:[a-z_]+\.)?nightmarestorm\.[a-z_0-9.]+[a-z0-9_])"', java)):
    if k.endswith(('.', '_')) or k.startswith('nightmarestorm.'): continue
    if re.search(r'"' + re.escape(k) + r'"\s*\+', java): continue   # prefix of a dynamic key
    need(k)
# Cinematic lines and titles
cin = open(os.path.join(B, 'java/com/nightmarestorm/story/Cinematics.java')).read()
for script, n in re.findall(r'c\("([a-z_]+)", (\d+)\)', cin): need(f'cine.nightmarestorm.{script}.{n}')
for k in re.findall(r'"(title\.nightmarestorm\.[a-z_]+)"', cin): need(k); need(k + '.sub')
for sp in set(re.findall(r'\.say\(\d+, "([a-z_]+)"', cin)): need(f'speaker.nightmarestorm.{sp}')
lb = open(os.path.join(B, 'java/com/nightmarestorm/story/Lorebook.java')).read()
for d, n in re.findall(r'PAGES.put\("([a-z_0-9]+)", (\d+)\)', lb):
    need(f'document.nightmarestorm.{d}.title'); need(f'document.nightmarestorm.{d}.author')
    for i in range(int(n)): need(f'document.nightmarestorm.{d}.page.{i}')
for tape, body in re.findall(r'TAPES.put\("([a-z_0-9]+)", List.of\((.*?)\)\);', lb, re.S):
    need(f'tape.nightmarestorm.{tape}.title'); need(f'tape.nightmarestorm.{tape}.label')
    for i, sp in enumerate(re.findall(r'TapeLine\("([a-z]+)"', body)):
        need(f'tape.nightmarestorm.{tape}.line.{i}'); need(f'speaker.nightmarestorm.{sp}')
for m in re.findall(r'"(memory_[a-z_]+)"', lb): need(f'memory.nightmarestorm.{m}.title')
for f in ('mara', 'theo', 'iris'):
    need(f'friend.nightmarestorm.{f}'); need(f'horror.nightmarestorm.false_friend.{f}'); need(f'boss.nightmarestorm.stormbringer.mimic_{f}')
    for g in ('manor', 'forest', 'drowned', 'storm'):
        for i in range(3): need(f'friend.nightmarestorm.{f}.talk.{g}.{i}')
    for i in range(4): need(f'friend.nightmarestorm.{f}.idle.{i}')
for f, t in re.findall(r'friendSays\([a-z]+, Friend\.([A-Z]+), "([a-z_.]+)"\)', java): need(f'friend.nightmarestorm.{f.lower()}.{t}')
for i in range(8): need(f'horror.nightmarestorm.whisper.{i}')
for i in range(24): need(f'credits.nightmarestorm.line.{i}')
for k in re.findall(r'"objective\.nightmarestorm\.[a-z_]+"', java): need(k.strip('"'))
for k in re.findall(r'status\([^"]*"([a-z_]+)"', java):
    if not k.endswith('_'): need(f'hud.nightmarestorm.{k}')
for l in ('right_arm', 'left_arm', 'legs'): need(f'injury.nightmarestorm.severed.{l}'); need(f'hud.nightmarestorm.severed_{l}')
for k in ('ashgrave', 'widow', 'storm'): need(f'block.nightmarestorm.sealed_gate.locked.{k}')
for s in ('guests', 'widow', 'king', 'storm', 'edmund', 'landscape'): need(f'painting.nightmarestorm.{s}')
sj = json.load(open(os.path.join(B, 'resources/assets/nightmarestorm/sounds.json')))
for k, v in sj.items():
    if 'subtitle' in v: need(v['subtitle'])
for k in re.findall(r'reg\("([a-z_0-9]+)"', open(os.path.join(B, 'java/com/nightmarestorm/core/ModItems.java')).read()):
    need(f'item.nightmarestorm.{k}')
for k in re.findall(r'egg\("([a-z_]+)"', open(os.path.join(B, 'java/com/nightmarestorm/core/ModItems.java')).read()):
    need(f'item.nightmarestorm.{k}_spawn_egg')
for k in re.findall(r'(?:simple|item|registerBlock)\("([a-z_0-9]+)"', open(os.path.join(B, 'java/com/nightmarestorm/core/ModBlocks.java')).read()):
    need(f'block.nightmarestorm.{k}')
for k in re.findall(r'(?:mob|boss|register)\("([a-z_]+)"', open(os.path.join(B, 'java/com/nightmarestorm/core/ModEntities.java')).read()):
    need(f'entity.nightmarestorm.{k}')
for k in re.findall(r'register\("([a-z_]+)"', open(os.path.join(B, 'java/com/nightmarestorm/core/ModEffects.java')).read()):
    need(f'effect.nightmarestorm.{k}')
dt = os.path.join(B, 'resources/data/nightmarestorm/damage_type')
for f in os.listdir(dt):
    mid = json.load(open(os.path.join(dt, f)))['message_id']
    need(f'death.attack.{mid}'); need(f'death.attack.{mid}.player')
missing = sorted(set(missing))
print('missing:', len(missing))
for m in missing: print('  ', m)
sys.exit(1 if missing else 0)
