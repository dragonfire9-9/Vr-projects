"""Voices for 'In This Town: The Password'. Run from a folder holding kokoro-v1.0.onnx + voices-v1.0.bin.
Writes v4/<id>.wav and v4/vo4.json (line timings drive both the picture and the sound mix)."""
import json, os, numpy as np, soundfile as sf, librosa
from kokoro_onnx import Kokoro
k = Kokoro('kokoro-v1.0.onnx', 'voices-v1.0.bin')
os.makedirs('v4', exist_ok=True)
# same cast voices as The Count
V = {
    'narr': (0.6 * k.get_voice_style('am_michael') + 0.4 * k.get_voice_style('am_onyx'), 0.86, 0),
    'dad':  (k.get_voice_style('am_onyx'), 0.84, -1),
    'kid':  (k.get_voice_style('am_puck'), 0.9, 4),
    'mom':  (k.get_voice_style('af_heart'), 0.86, 0),
    'momp': (k.get_voice_style('af_heart'), 1.0, 1),     # mom panicking: faster, a bit higher
    'thing': (k.get_voice_style('af_heart'), 0.74, -5),
}
# id, speaker, text, pause after (s)
LINES = [
    ('n1', 'narr', 'In this town, every family has a password.', 0.35),
    ('n2', 'narr', 'If someone knocks after midnight, you ask for it.', 0.3),
    ('n3', 'narr', 'No password... no door.', 0.6),
    ('m1', 'mom', 'Ours is moth. Never say it out loud.', 0.35),
    ('d1', 'dad', "Back before midnight, bud. Lock it.", 1.7),
    ('n4', 'narr', "They weren't back before midnight.", 3.4),
    ('d2', 'dad', "Buddy, it's us. Open up.", 0.45),
    ('k1', 'kid', 'Password?', 0.55),
    ('d3', 'dad', "Come on, it's freezing out here.", 0.45),
    ('k2', 'kid', 'Password.', 0.6),
    ('m2', 'momp', "It's... it's... I can't remember!", 0.3),
    ('m3', 'momp', "Please, it's right behind us!", 0.5),
    ('n5', 'narr', 'Mom never forgot anything.', 1.3),
    ('k3', 'kid', 'No password. No door.', 1.5),
    ('m5', 'momp', "Wait! Wait, it's... moth!", 2.7),   # cut off on the first sound of the password
    ('m4', 'mom', 'Moth.', 1.1),
    ('k4', 'kid', 'Mom!', 1.6),
    ('x1', 'thing', 'Thank you, sweetie.', 1.0),
    ('n6', 'narr', 'She did remember the password.', 0.45),
    ('n7', 'narr', 'Eventually.', 2.2),
]
SR = 24000; t = 1.2; meta = []
for lid, spk, text, pause in LINES:
    style, speed, semis = V[spk]
    s, sr = k.create(text, voice=style, speed=speed, lang='en-us')
    nz = np.where(np.abs(s) > 0.01)[0]; s = s[max(0, nz[0] - 240): nz[-1] + 1500].astype(np.float32)
    if semis: s = librosa.effects.pitch_shift(s, sr=SR, n_steps=semis)
    if lid == 'm1': s = s * 0.7          # mom says it quietly, close to his ear
    if lid == 'm5':  # she's taken just as she remembers: keep only the 'm' of 'moth'
        env = np.convolve(np.abs(s), np.ones(480) / 480, 'same'); quiet = env < 0.012
        runs, i = [], 0
        while i < len(s):
            if quiet[i]:
                j = i
                while j < len(s) and quiet[j]: j += 1
                if j - i > 2400 and j < len(s) - 2400: runs.append((i, j))
                i = j
            else: i += 1
        on = runs[-1][1] if runs else int(len(s) * .8)   # onset of the last word after the '...' gap
        cut = on + int(0.075 * SR); s = s[:cut].copy(); s[-240:] *= np.linspace(1, 0, 240)
    sf.write(f'v4/{lid}.wav', s, SR)
    d = len(s) / SR
    meta.append({'id': lid, 'spk': 'mom' if spk == 'momp' else spk, 'text': text, 'start': round(t, 3), 'end': round(t + d, 3)})
    t += d + pause
json.dump({'total': t, 'lines': meta}, open('v4/vo4.json', 'w'), indent=1)
print(round(t, 2))
for m in meta: print(m['id'], m['spk'], m['start'], m['end'], m['text'])
