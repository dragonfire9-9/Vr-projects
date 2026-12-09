import json, numpy as np, soundfile as sf
from kokoro_onnx import Kokoro
k = Kokoro('kokoro-v1.0.onnx', 'voices-v1.0.bin')
voice = 0.6 * k.get_voice_style('am_michael') + 0.4 * k.get_voice_style('am_onyx')

# (id, text, pause_after_seconds)
LINES = [
    ('town',   'In this town...', 0.7),
    ('inside', 'everybody goes inside before dark.', 0.6),
    ('lock',   'They lock their doors.', 0.35),
    ('blinds', 'They close the blinds.', 0.6),
    ('kids',   'Nobody plays outside. Not even the kids.', 0.6),
    ('grandma','Even grandma stopped going to bingo.', 0.9),
    ('rumor',  'They say, if you hear a ball bouncing after midnight...', 0.5),
    ('look',   "you don't look.", 1.4),
    ('except', 'Except me.', 0.9),
    ('huss1',  'Huss.', 0.55),
    ('huss2',  'Huss.', 0.55),
    ('huss3',  'Huss.', 1.0),
    ('night1', 'Every night, I practice.', 0.4),
    ('night2', 'Every night, the court lights flicker.', 0.5),
    ('night3', 'And every night... someone new is watching from the fence.', 1.3),
    ('tonight','Tonight...', 0.6),
    ('stop',   "the bouncing didn't stop, when I stopped.", 2.6),
    ('play',   'He just wanted to play one on one.', 0.9),
    ('undef',  "He's undefeated.", 2.0),
]
SR = 24000
lead = 0.8
audio = [np.zeros(int(lead * SR), dtype=np.float32)]
t = lead
meta = []
for lid, text, pause in LINES:
    samples, sr = k.create(text, voice=voice, speed=0.88, lang='en-us')
    assert sr == SR
    # trim silence
    nz = np.where(np.abs(samples) > 0.01)[0]
    samples = samples[max(0, nz[0] - 200): nz[-1] + 1200]
    d = len(samples) / SR
    meta.append({'id': lid, 'text': text, 'start': round(t, 3), 'end': round(t + d, 3)})
    audio += [samples.astype(np.float32), np.zeros(int(pause * SR), dtype=np.float32)]
    t += d + pause
full = np.concatenate(audio)
sf.write('vo.wav', full, SR)
json.dump({'total': t, 'lines': meta}, open('vo.json', 'w'), indent=1)
print(round(t, 2))
for m in meta: print(m)
