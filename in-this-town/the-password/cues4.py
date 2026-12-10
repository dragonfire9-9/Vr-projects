"""Shared event times for picture (index.html) and sound (audio4.py), derived from the voice timings."""
import json
vo = json.load(open('vo4.json')); L = {l['id']: l for l in vo['lines']}
s = lambda i: L[i]['start']; e = lambda i: L[i]['end']
C = {}
C['end'] = vo['total'] + 0.6
C['open1'] = s('d1') - 0.2                  # dad already holding the door open (just the creak tail)
C['exit'] = e('d1') + 0.05                  # parents step out
C['door_close'] = e('d1') + 0.95
C['bolt_lock'] = e('d1') + 1.45
C['bell'] = [s('n4') - 0.15, e('n4') + 0.35]          # distant church bell: midnight
C['knock1'] = [e('n4') + 2.05, e('n4') + 2.4, e('n4') + 2.75]
C['knock2'] = [s('d3') - 0.42, s('d3') - 0.18]
C['pound1'] = [e('m2') + 0.04, e('m2') + 0.2, e('m3') + 0.08, e('m3') + 0.3, e('m3') + 0.52]
C['pound2'] = [e('k3') + 0.12 + i * 0.22 for i in range(6)]
C['taken'] = e('m5')                         # mom cut off on the 'm' of the password; power dies
C['soft'] = [s('m4') - 1.35, s('m4') - 1.0, s('m4') - 0.65]
C['bolt_unlock'] = e('m4') + 0.55
C['door_open'] = e('k4') + 0.1
C['face_turn'] = s('x1') - 0.25
C['door_shut'] = e('n7') + 0.25
C['black'] = C['door_shut'] + 0.12
json.dump(C, open('cues4.json', 'w'), indent=1)
print(json.dumps(C, indent=1))
