import json, os, numpy as np, soundfile as sf, librosa
from kokoro_onnx import Kokoro
k = Kokoro('kokoro-v1.0.onnx', 'voices-v1.0.bin')
os.makedirs('v3', exist_ok=True)
V = {
    'narr': (0.6 * k.get_voice_style('am_michael') + 0.4 * k.get_voice_style('am_onyx'), 0.86, 0),
    'dad':  (k.get_voice_style('am_onyx'), 0.8, -1),
    'kid':  (k.get_voice_style('am_puck'), 0.9, 4),
    'mom':  (k.get_voice_style('af_heart'), 0.85, 0),
    'thing': (k.get_voice_style('af_heart'), 0.72, -5),
}
# id, speaker, text, pause after (s)
LINES = [
    ('n1', 'narr', 'In this town... when the church bell rings after midnight...', 0.5),
    ('n2', 'narr', 'every family does the same thing.', 1.2),
    ('n3', 'narr', 'We stand in the living room.', 0.35),
    ('n4', 'narr', 'Lights off. Holding hands. Eyes closed.', 0.6),
    ('n5', 'narr', 'And we count.', 1.0),
    ('c1', 'dad', 'One.', 0.5), ('c2', 'kid', 'Two.', 0.5), ('c3', 'mom', 'Three.', 1.0),
    ('n6', 'narr', "It's always three.", 1.6),
    ('n7', 'narr', 'Tonight... the bell rang twice.', 2.6),
    ('d1', 'dad', 'One.', 0.6), ('d2', 'kid', 'Two.', 0.6), ('d3', 'mom', 'Three.', 3.2),
    ('d4', 'mom', 'Four.', 2.2),
    ('n8', 'narr', 'Mom was holding my hand...', 0.7),
    ('n9', 'narr', 'so why did her voice come from upstairs?', 1.6),
    ('w1', 'dad', "Don't... open... your eyes.", 1.4),
    ('n10', 'narr', "I didn't.", 0.9),
    ('n11', 'narr', 'But the fingers around mine...', 0.6),
    ('n12', 'narr', 'kept getting longer.', 3.0),
    ('x1', 'thing', 'Count again.', 3.5),
]
SR = 24000; t = 1.5; meta = []
for lid, spk, text, pause in LINES:
    style, speed, semis = V[spk]
    s, sr = k.create(text, voice=style, speed=speed, lang='en-us')
    nz = np.where(np.abs(s) > 0.01)[0]; s = s[max(0, nz[0] - 240): nz[-1] + 1500].astype(np.float32)
    if semis: s = librosa.effects.pitch_shift(s, sr=SR, n_steps=semis)
    if spk == 'dad' and lid == 'w1':  # whisper-ish: soften
        s = s * 0.6
    sf.write(f'v3/{lid}.wav', s, SR)
    d = len(s) / SR
    meta.append({'id': lid, 'spk': spk, 'text': text, 'start': round(t, 3), 'end': round(t + d, 3)})
    t += d + pause
json.dump({'total': t, 'lines': meta}, open('v3/vo3.json', 'w'), indent=1)
print(round(t, 2))
for m in meta: print(m['id'], m['spk'], m['start'], m['end'], m['text'])
