import numpy as np, wave
SR = 44100; DUR = 20.0
a = np.zeros(int(SR * DUR))
rng = np.random.default_rng(1)

def add(t, sig, g=1.0):
    i = int(t * SR); n = min(len(sig), len(a) - i)
    if n > 0: a[i:i + n] += sig[:n] * g

def env(n, d): return np.exp(-np.arange(n) / (SR * d))
def thud(g=1.0):  # basketball bounce
    n = int(0.25 * SR); t = np.arange(n) / SR
    f = 95 * np.exp(-t * 8) + 55
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * env(n, 0.06)
    s += rng.normal(0, 1, n) * env(n, 0.008) * 0.4
    return s * g
def kick():
    n = int(0.3 * SR); t = np.arange(n) / SR
    return np.sin(2 * np.pi * np.cumsum(150 * np.exp(-t * 25) + 45) / SR) * env(n, 0.09)
def hat():
    n = int(0.05 * SR); return rng.normal(0, 1, n) * env(n, 0.012) * 0.25
def bass(f, dur):
    n = int(dur * SR); t = np.arange(n) / SR
    return np.sign(np.sin(2 * np.pi * f * t)) * 0.12 * env(n, 0.15)
def bonk():
    n = int(0.6 * SR); t = np.arange(n) / SR
    f = 900 * np.exp(-t * 6) + 250
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env(n, 0.18) * 0.7
def cricket(t0):
    n = int(0.18 * SR); t = np.arange(n) / SR
    s = np.sin(2 * np.pi * 4300 * t) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 45 * t))) * 0.05
    add(t0, s * np.hanning(n))
def whoosh():
    n = int(0.25 * SR); s = rng.normal(0, 1, n) * np.hanning(n) * 0.15
    return np.convolve(s, np.ones(30) / 30, 'same')

# party music in B (2.0-4.2) and D (6.8-9.0), 128 bpm
for s0, s1 in [(2.0, 4.2), (6.8, 9.0)]:
    beat = 60 / 128; t = s0; k = 0; notes = [55, 55, 65.4, 73.4]
    while t < s1 - 0.02:
        add(t, kick(), 0.9); add(t + beat / 2, hat())
        add(t, bass(notes[k % 4], beat * 0.9)); t += beat; k += 1

# dribble bounces: shots A (0-2) & E (9-11) P=0.6, contact at 0.24+0.6k; F/G P=0.9 from 11.2
for t in np.arange(0.24, 2.0, 0.6): add(t, thud(0.8))
for t in np.arange(0.24, 11.0, 0.6):
    if t >= 9.0: add(t, thud(0.8))
for i, t in enumerate(np.arange(11.2, 19.6, 0.9)): add(t, thud(1.0 if t < 14 else 0.6))
for t in [11.2, 12.1, 13.0]: add(t, whoosh())

add(5.55, bonk())  # ball hits head (shot C local 1.35)
add(5.75, thud(0.6)); add(6.15, thud(0.4))
# crickets for the deadpan ending
for t in np.arange(15.6, 19.5, 0.55): cricket(t)

a = np.tanh(a * 1.2) * 0.8
with wave.open('audio.wav', 'w') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((a * 32767).astype(np.int16).tobytes())
