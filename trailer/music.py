#!/usr/bin/env python3
"""Original score for the VR Projects trailer. Everything is synthesized here,
except the thunder/rain one-shots, which come from the user's own Lumina mod
(procedurally generated originals)."""
import numpy as np, subprocess, sys
from scipy.signal import butter, sosfilt, fftconvolve

SR = 48000
DUR = 56.0
N = int(SR * DUR)
rng = np.random.default_rng(7)
L = np.zeros(N); R = np.zeros(N)       # dry bus
RV = np.zeros(N)                       # reverb send (mono)

def note(n):  # midi -> Hz
    return 440.0 * 2 ** ((n - 69) / 12)
NAMES = {'C':0,'C#':1,'Db':1,'D':2,'D#':3,'Eb':3,'E':4,'F':5,'F#':6,'Gb':6,'G':7,'G#':8,'Ab':8,'A':9,'A#':10,'Bb':10,'B':11}
def m(s):  # 'D3' -> midi
    return 12 * (int(s[-1]) + 1) + NAMES[s[:-1]]

def lp(x, f, order=2): return sosfilt(butter(order, min(f, SR/2-100), 'low', fs=SR, output='sos'), x)
def hp(x, f, order=2): return sosfilt(butter(order, f, 'high', fs=SR, output='sos'), x)
def bp(x, lo, hi): return sosfilt(butter(2, [lo, hi], 'band', fs=SR, output='sos'), x)

def add(sig, t0, gain=1.0, pan=0.0, rv=0.0):
    i = int(t0 * SR)
    if i >= N: return
    sig = sig[:N - i]
    gl = gain * np.cos((pan + 1) * np.pi / 4); gr = gain * np.sin((pan + 1) * np.pi / 4)
    L[i:i+len(sig)] += sig * gl; R[i:i+len(sig)] += sig * gr
    if rv: RV[i:i+len(sig)] += sig * gain * rv

def env(n, a, d_end=None, rel=0.05):
    e = np.ones(n); na = max(1, int(a * SR)); nr = max(1, int(rel * SR))
    e[:na] = np.linspace(0, 1, na)
    e[-nr:] *= np.linspace(1, 0, nr)
    return e

def saw(f, dur, detune=0.0):
    t = np.arange(int(dur * SR)) / SR
    ph = (f * (1 + detune) * t + rng.random()) % 1.0
    return 2 * ph - 1

def pad(notes, t0, dur, gain=0.12, cutoff=1800, att=0.8, rel=1.2, rv=0.6):
    n = int((dur + rel) * SR)
    s = np.zeros(n)
    for nn in notes:
        f = note(nn)
        for d in (-0.006, 0.0, 0.0055):
            s += saw(f, dur + rel, d)[:n]
    s = lp(s, cutoff, 2) / (3 * len(notes))
    e = np.ones(n); na = int(att * SR); e[:na] = np.linspace(0, 1, na) ** 2
    nr = int(rel * SR); e[-nr:] = np.linspace(1, 0, nr) ** 2
    s *= e
    add(s, t0, gain, -0.25, rv); add(s[::-1][::-1] * 0.9, t0 + 0.012, gain, 0.25, 0)

def pluck(nn, t0, gain=0.10, dec=0.35, pan=0.0, bright=4000, rv=0.35):
    f = note(nn); n = int((dec * 5) * SR); t = np.arange(n) / SR
    s = (saw(f, n / SR, 0.002)[:n] + 0.6 * np.sin(2 * np.pi * f * t))
    s = lp(s, bright, 2) * np.exp(-t / dec)
    s[:64] *= np.linspace(0, 1, 64)
    add(s, t0, gain, pan, rv)

def bass(nn, t0, dur, gain=0.22):
    f = note(nn); n = int(dur * SR); t = np.arange(n) / SR
    s = np.sin(2 * np.pi * f * t) + 0.35 * lp(saw(f, dur)[:n], 500)
    s *= np.exp(-t / (dur * 0.9)); s[:96] *= np.linspace(0, 1, 96); s[-200:] *= np.linspace(1, 0, 200)
    add(s, t0, gain, 0, 0.05)

def bell(nn, t0, gain=0.09, pan=0.0, rv=0.7):
    f = note(nn); n = int(3.5 * SR); t = np.arange(n) / SR
    s = (np.sin(2*np.pi*f*t) * np.exp(-t/1.4) + 0.5*np.sin(2*np.pi*f*2.76*t)*np.exp(-t/0.6)
         + 0.25*np.sin(2*np.pi*f*5.4*t)*np.exp(-t/0.25) + 0.15*np.sin(2*np.pi*f*8.93*t)*np.exp(-t/0.12))
    s[:48] *= np.linspace(0, 1, 48)
    add(s, t0, gain, pan, rv)

def kick(t0, gain=0.55):
    n = int(0.5 * SR); t = np.arange(n) / SR
    f = 45 + 110 * np.exp(-t * 28)
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 7)
    s += 0.15 * lp(rng.standard_normal(n), 3000) * np.exp(-t * 90)
    add(s, t0, gain, 0, 0.02)

def snare(t0, gain=0.25, rv=0.25):
    n = int(0.35 * SR); t = np.arange(n) / SR
    s = bp(rng.standard_normal(n), 900, 7000) * np.exp(-t * 16) + 0.5 * np.sin(2*np.pi*190*t) * np.exp(-t*25)
    add(s, t0, gain, 0.05, rv)

def hat(t0, gain=0.06, pan=0.3, dec=40):
    n = int(0.12 * SR); t = np.arange(n) / SR
    s = hp(rng.standard_normal(n), 7000) * np.exp(-t * dec)
    add(s, t0, gain, pan, 0.05)

def taiko(t0, gain=0.6, rv=0.5):
    n = int(1.6 * SR); t = np.arange(n) / SR
    f = 52 + 50 * np.exp(-t * 12)
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 3.2)
    s += 0.35 * lp(rng.standard_normal(n), 900) * np.exp(-t * 20)
    add(s, t0, gain, 0, rv)

def boom(t0, gain=0.9, length=4.0):
    gain *= 0.6
    n = int(length * SR); t = np.arange(n) / SR
    f = 30 + 70 * np.exp(-t * 4)
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 0.9)
    s += 0.5 * lp(rng.standard_normal(n), 400) * np.exp(-t * 2.5)
    s += 0.25 * bp(rng.standard_normal(n), 2000, 9000) * np.exp(-t * 3)   # crash air
    s[:48] *= np.linspace(0, 1, 48)
    add(s, t0, gain, 0, 0.5)

def riser(t0, dur, gain=0.18):
    n = int(dur * SR); t = np.arange(n) / SR
    noise = rng.standard_normal(n)
    # sweep: blend low->high bands
    lo = bp(noise, 300, 1500); hi = bp(noise, 2500, 12000)
    k = (t / dur) ** 2
    s = (lo * (1 - k) + hi * k) * k
    f = 200 * 2 ** (3 * t / dur)
    s += 0.3 * np.sin(2 * np.pi * np.cumsum(f) / SR) * k
    add(s, t0, gain, 0, 0.4)

def load_ogg(path):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)

src = sys.argv[1]
thunder = [load_ogg(f'{src}/thunder1.ogg'), load_ogg(f'{src}/thunder2.ogg')]
rain = load_ogg(f'{src}/rain1.ogg')

# ---------------- A: cold open 0-5 ----------------
pad([m('D2'), m('A2')], 0.0, 4.6, gain=0.16, cutoff=500, att=2.0, rel=0.8, rv=0.5)
riser(1.2, 1.65, 0.12)
add(thunder[0], 2.85, 0.7, -0.2, 0.3)
boom(2.95, 0.85, 3.0)
pad([m('D3'), m('F3'), m('A3'), m('D4')], 2.95, 1.6, gain=0.14, cutoff=2400, att=0.05, rel=0.9, rv=0.8)
bell(m('D5'), 3.0, 0.07, 0.3); bell(m('A5'), 3.5, 0.05, -0.3)

# ---------------- B: Nightmare 5-19 ----------------
r_need = int(14.2 * SR); rl = np.tile(rain, r_need // len(rain) + 1)[:r_need]
rl[:SR] *= np.linspace(0, 1, SR); rl[-SR//2:] *= np.linspace(1, 0, SR//2)
add(rl, 4.8, 0.35, 0.0, 0.0)
chords_b = [(5, ['D3','F3','A3']), (9, ['Bb2','D3','F3']), (13, ['G2','Bb2','D3']), (17, ['A2','C#3','E3'])]
for t0, ch in chords_b:
    d = 4 if t0 < 17 else 2
    pad([m(c) for c in ch] + [m(ch[0]) + 12], t0, d, gain=0.13, cutoff=1200, att=1.0, rel=1.0, rv=0.7)
roots_b = {5:'D2', 9:'Bb1', 13:'G1', 17:'A1'}
for t0, root in roots_b.items():
    d = 4 if t0 < 17 else 2
    for k in range(int(d / 0.25)):
        nn = m(root) + (12 if k % 4 == 2 else 0)
        pluck(nn, t0 + k * 0.25, gain=0.07 if t0 == 5 else 0.09, dec=0.12, bright=900, rv=0.15)
for b in range(9 * 2, 19 * 2):           # taiko on beats 1 and 3 from 9s
    t0 = b * 0.5
    if b % 4 == 0: taiko(t0, 0.55)
    elif b % 4 == 2: taiko(t0, 0.35)
    if t0 >= 15 and b % 2 == 1: taiko(t0 + 0.25, 0.18)
melody = [('D5',9.0),('F5',9.5),('E5',10.0),('A4',11.0),('Bb4',13.0),('A4',13.5),('G4',14.0),('D5',15.0),('C#5',17.0),('E5',17.5),('A5',18.0)]
for nn, t0 in melody: bell(m(nn), t0, 0.06, 0.35, 0.8)
for i, s in enumerate([5.9, 10.4, 14.1, 18.55]):
    add(thunder[i % 2], s, 0.55, (-0.4, 0.4, -0.2, 0.2)[i], 0.25)
riser(17.2, 1.8, 0.16)

# ---------------- C: SoulCraft 19-31 ----------------
boom(19.0, 0.5, 2.0)
chords_c = [(19, ['F3','A3','C4','E4'], 'F1'), (23, ['C3','E3','G3','D4'], 'C2'), (27, ['D3','F3','A3','C4'], 'D2'), (29, ['Bb2','D3','F3','A3'], 'Bb1')]
for t0, ch, root in chords_c:
    d = 4 if t0 < 27 else 2
    pad([m(c) for c in ch], t0, d, gain=0.09, cutoff=2600, att=0.3, rel=0.6, rv=0.5)
    arp = [m(c) + 12 for c in ch]
    for k in range(int(d / 0.125)):
        nn = arp[[0, 1, 2, 3, 2, 1][k % 6]]
        pluck(nn, t0 + k * 0.125, gain=0.045, dec=0.18, pan=(-0.4 if k % 2 else 0.4), bright=5200, rv=0.3)
    for k in range(int(d / 0.5)):
        bass(m(root) + 12, t0 + k * 0.5, 0.45, 0.2)
for b in range(19 * 2, 31 * 2):
    t0 = b * 0.5
    kick(t0, 0.5)
    hat(t0 + 0.25, 0.07)
    if t0 >= 23 and b % 2 == 1: snare(t0, 0.22)
riser(29.5, 1.5, 0.14)

# ---------------- D: Lumina 31-43 ----------------
boom(31.0, 0.45, 2.5)
chords_d = [(31, ['Bb2','D3','F3','A3'], 'Bb1'), (35, ['A2','C3','F3','A3'], 'F1'), (39, ['G2','Bb2','D3','F3'], 'G1'), (41, ['A2','D3','E3','A3'], 'A1')]
for t0, ch, root in chords_d:
    d = 4 if t0 < 39 else 2
    pad([m(c) for c in ch] + [m(ch[1]) + 12], t0, d, gain=0.12, cutoff=3200, att=0.6, rel=1.0, rv=0.8)
    arp = [m(c) + 24 for c in ch]
    for k in range(int(d / 0.25)):
        pluck(arp[k % 4], t0 + k * 0.25, gain=0.035, dec=0.4, pan=np.sin(k) * 0.5, bright=7000, rv=0.6)
    for k in range(int(d / 1.0)):
        bass(m(root) + 12, t0 + k, 0.95, 0.18)
for b in range(31 * 2, 43 * 2):
    t0 = b * 0.5
    if b % 4 == 0: kick(t0, 0.45)
    if b % 4 == 2: snare(t0, 0.15, 0.5)
    hat(t0, 0.035, -0.3, 60)
for i in range(4):                       # chimes on each feature line
    bell(m(['A5', 'C6', 'D6', 'F6'][i]), 31 + 3.2 + i * 1.9, 0.08, (-0.3, 0.3, -0.2, 0.2)[i])
riser(41.3, 1.7, 0.16)

# ---------------- E: In This Town 43-49 ----------------
kick(43.0, 0.6); boom(43.0, 0.35, 1.5)
prog = [(43.0, ['D3','F3','A3'], 'D2'), (44.5, ['Bb2','D3','F3'], 'Bb1'), (46.0, ['C3','E3','G3'], 'C2'), (47.5, ['A2','C#3','E3'], 'A1')]
for t0, ch, root in prog:
    pad([m(c) for c in ch], t0, 1.5, gain=0.10, cutoff=3000, att=0.02, rel=0.3, rv=0.4)
    for k in range(6):
        bass(m(root) + 12, t0 + k * 0.25, 0.22, 0.2)
        pluck(m(ch[k % 3]) + 12, t0 + k * 0.25, 0.05, 0.15, 0.3 * (-1) ** k, 4500, 0.2)
for b in range(43 * 4, 49 * 4):         # 16th grid
    t0 = b * 0.25
    if b % 4 == 0: kick(t0, 0.55)
    if b % 8 == 4: snare(t0, 0.26)
    hat(t0, 0.05 if b % 2 else 0.03, 0.3)
riser(47.6, 1.4, 0.18)

# ---------------- F: Outro 49-56 ----------------
boom(49.0, 0.8, 4.0)
pad([m('D3'), m('A3'), m('E4'), m('F4')], 49.0, 3.2, gain=0.12, cutoff=2000, att=0.05, rel=1.0, rv=0.9)
for i, nn in enumerate(['A4', 'F4', 'E4', 'D4']):
    bell(m(nn), 49.6 + i * 0.6, 0.06, (-0.2, 0.2, -0.1, 0.1)[i])
riser(51.4, 1.0, 0.14)
add(thunder[1], 52.3, 0.4, 0.0, 0.3)
boom(52.4, 0.9, 3.6)
pad([m('D3'), m('F#3'), m('A3'), m('D4'), m('A4')], 52.4, 2.6, gain=0.15, cutoff=2600, att=0.05, rel=1.0, rv=1.0)
bell(m('D6'), 52.45, 0.07, 0.2); bell(m('F#5'), 52.9, 0.05, -0.2); bell(m('A5'), 53.4, 0.05, 0.1)

# ---------------- reverb + master ----------------
def ir(seed, secs=2.6):
    g = np.random.default_rng(seed); n = int(secs * SR); t = np.arange(n) / SR
    return lp(g.standard_normal(n), 6000) * np.exp(-t * 2.4)
irl, irr = ir(1), ir(2)
wl = fftconvolve(RV, irl)[:N]; wr = fftconvolve(RV, irr)[:N]
sc = np.max(np.abs(np.concatenate([wl, wr]))) + 1e-9
wl *= 0.35 / sc * np.max(np.abs(RV)); wr *= 0.35 / sc * np.max(np.abs(RV))
outL = L + wl; outR = R + wr
st = np.stack([outL, outR], 1)
st = hp(st.T, 25).T
st /= np.max(np.abs(st)) + 1e-9
st = np.tanh(st * 1.6) / np.tanh(1.6)
# fade the very end
fe = int(1.2 * SR); st[-fe:] *= np.linspace(1, 0, fe)[:, None]
st *= 0.89
pcm = (st * 32767).astype(np.int16)
import wave
with wave.open(sys.argv[2], 'wb') as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
print('wrote', sys.argv[2])
