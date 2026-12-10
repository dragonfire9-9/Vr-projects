"""Sound for 'In This Town: The Password'. Only dialogue, story effects and an original synthesized score.
Reads vo4.json + cues4.json and the voice takes in vo/ (or VO_DIR). Writes final_audio4.wav (44.1 kHz stereo)."""
import json, os, numpy as np, soundfile as sf
from scipy import signal
SR = 44100
vo = json.load(open('vo4.json')); L = {l['id']: l for l in vo['lines']}; C = json.load(open('cues4.json'))
VO_DIR = os.environ.get('VO_DIR', 'vo')
END = C['end']; N = int(END * SR); t_ = np.arange(N) / SR
rng = np.random.default_rng(4)

def buf(): return np.zeros((N, 2))
def place(b, t, sig, g=1.0, pan=0.0):
    sig = np.asarray(sig, dtype=float)
    if sig.ndim == 1: sig = np.stack([sig * np.sqrt((1 - pan) / 2) * 1.414, sig * np.sqrt((1 + pan) / 2) * 1.414], 1)
    i = int(t * SR); j = 0
    if i < 0: j = -i; i = 0
    n = min(len(sig) - j, N - i)
    if n > 0: b[i:i + n] += sig[j:j + n] * g
def tt(d): return np.arange(int(d * SR)) / SR
def bp(x, lo, hi, order=2): return signal.sosfilt(signal.butter(order, [lo, hi], 'bandpass', fs=SR, output='sos'), x, axis=0)
def lpf(x, f, order=2): return signal.sosfilt(signal.butter(order, f, 'low', fs=SR, output='sos'), x, axis=0)
def hpf(x, f, order=2): return signal.sosfilt(signal.butter(order, f, 'high', fs=SR, output='sos'), x, axis=0)
def reson(x, f, q): b, a = signal.iirpeak(f, q, fs=SR); return signal.lfilter(b, a, x)
def make_ir(dur, decay, bright, predelay, seed):
    r = np.random.default_rng(seed); n = int(dur * SR); ir = np.zeros((n, 2))
    for c in range(2): ir[:, c] = lpf(r.normal(0, 1, n) * np.exp(-np.arange(n) / (SR * decay)), bright)
    ir = np.vstack([np.zeros((int(predelay * SR), 2)), ir]); return ir / np.sqrt((ir ** 2).sum() / 2)
def verb(b, ir, wet):
    out = np.zeros_like(b)
    for c in range(2): out[:, c] = signal.fftconvolve(b[:, c], ir[:, c])[:N]
    return b + out * wet
IR_TINY = make_ir(.18, .03, 6000, .004, 4); IR_ROOM = make_ir(1.0, .2, 5000, .008, 1); IR_OUT = make_ir(5.0, 1.4, 4000, .06, 3); IR_MUSIC = make_ir(3.0, .8, 7000, .02, 7)

# ---------------- sources ----------------
def knock(hard=1.0, seed=0):
    r = np.random.default_rng(seed); d = tt(.35); x = np.zeros(len(d)); x[0] = 1; x[int(.0015 * SR)] = .5 * r.random()
    body = reson(x, 110 * (1 + .05 * r.random()), 5) * 1.6 + reson(x, 240, 7) + reson(x, 520, 9) * .7 + reson(x, 1100, 10) * .35
    tr = bp(r.normal(0, 1, len(d)), 1500, 6000) * np.exp(-d / .004) * .25
    y = (body + tr) * np.exp(-d / (.05 + .05 * hard))
    if hard > 1.2: y = np.tanh(y * hard * 1.5) / 1.2 + lpf(np.sin(2 * np.pi * np.cumsum(70 * np.exp(-d * 30) + 45) / SR) * np.exp(-d / .08), 300) * .5 * hard
    return y * .9
def rattle(dur=.25, g=1.0, seed=0):  # the chain lock/brass knob buzzing against the door after a hard hit
    r = np.random.default_rng(seed); d = tt(dur); x = (r.random(len(d)) < .004).astype(float) * r.uniform(.3, 1, len(d))
    return (reson(x, 3100, 14) + reson(x, 4700, 18) * .6) * np.exp(-d / (dur * .35)) * g * .25
def slam(g=1.0):
    d = tt(1.6); sub = np.sin(2 * np.pi * np.cumsum(60 * np.exp(-d * 12) + 32) / SR) * np.exp(-d / .35)
    body = lpf(rng.normal(0, 1, len(d)), 500) * np.exp(-d / .12); crack = hpf(rng.normal(0, 1, len(d)), 2500) * np.exp(-d / .02)
    return np.tanh((sub * 1.3 + body * 1.4 + crack * .5) * 1.4) * g
def door_close():
    d = tt(.9); thud = np.sin(2 * np.pi * np.cumsum(85 * np.exp(-d * 20) + 55) / SR) * np.exp(-d / .09)
    x = np.zeros(len(d)); i = int(.11 * SR); x[i] = 1; x[i + int(.018 * SR)] = .6
    latch = reson(x, 2900, 14) + reson(x, 1700, 9) * .6
    return lpf(thud, 400) * 1.1 + latch * np.exp(-np.maximum(0, d - .11) / .03) * .6 + lpf(rng.normal(0, 1, len(d)), 900) * np.exp(-d / .05) * .25
def deadbolt(lock=True):
    d = tt(.45); x = np.zeros(len(d)); ts = [0, .07, .16] if lock else [0, .09, .14]
    for k, tk in enumerate(ts): x[int(tk * SR)] = [.5, .35, 1.0][k]
    y = reson(x, 2300, 16) + reson(x, 3700, 20) * .7 + reson(x, 900, 8) * .5 + reson(x, 5400, 25) * .3
    slide = bp(rng.normal(0, 1, len(d)), 2500, 7000) * ((d > ts[0]) & (d < ts[2])) * .05
    return (y + slide) * np.exp(-d / .2) * .7
def creak(dur=1.1, f=1.0, seed=0):
    r = np.random.default_rng(seed); d = tt(dur); x = np.zeros(len(d))
    rate = (28 + 20 * np.sin(np.pi * d / dur) ** 2) * f; ph = np.cumsum(rate / SR); idx = np.where(np.diff(np.floor(ph)) > 0)[0]; x[idx] = r.uniform(.4, 1, len(idx))
    y = sum(reson(x, fr * f, q) * g for fr, q, g in [(170, 8, 1), (390, 10, .7), (820, 12, .45), (1500, 14, .2)])
    return y * np.hanning(len(d)) * .5
BELL = [(0.5, 1.0, 9), (1.0, .8, 6), (1.19, .6, 4), (1.5, .45, 3.2), (2.0, .55, 2.6), (2.51, .3, 2), (2.66, .25, 1.8), (3.01, .2, 1.4), (4.16, .15, 1.0), (5.43, .1, .7)]
def bell(f0=196, dur=7.0):
    d = tt(dur); s = np.zeros(len(d))
    for r_, a, dec in BELL:
        for det in (0, .0025): s += a * .5 * np.sin(2 * np.pi * f0 * r_ * (1 + det) * d + rng.random() * 6) * np.exp(-d / dec)
    return (s + bp(rng.normal(0, 1, len(d)), 1500, 6000) * np.exp(-d / .01) * .8) * np.minimum(1, d / .002)
def bulb_pop():
    d = tt(.25); x = np.zeros(len(d)); x[0] = 1
    return (reson(x, 4200, 6) + hpf(rng.normal(0, 1, len(d)), 3000) * np.exp(-d / .006) * .6) * np.exp(-d / .03) * .5
def screech(dur=1.2, g=1.0):
    d = tt(dur); y = np.zeros(len(d))
    for f in (622, 659, 698, 932, 988): y += signal.sawtooth(2 * np.pi * np.cumsum(f * (1 + .006 * np.sin(2 * np.pi * 6.3 * d + f))) / SR) * .2
    return bp(y, 400, 6000) * np.minimum(1, d / .03) * np.exp(-d / (dur * .5)) * g

# ---------------- music (original) ----------------
def tine(f, dur=2.4, bright=1.0):  # music-box tine
    d = tt(dur); y = np.zeros(len(d))
    for r_, a, dec in [(1, 1, 1.3), (2.0, .3 * bright, .6), (3.0, .12 * bright, .35), (5.04, .08 * bright, .18), (8.1, .05 * bright, .08)]:
        y += a * np.sin(2 * np.pi * f * r_ * d) * np.exp(-d / dec)
    click = hpf(rng.normal(0, 1, len(d)), 5000) * np.exp(-d / .002) * .15
    return (y + click) * np.minimum(1, d / .002) * .3
NOTE = lambda n: 440 * 2 ** ((n - 69) / 12)
def pad(freqs, gain_curve, detune=.0035, cutoff=900):
    y = np.zeros(N)
    for f in freqs:
        for dt in (-detune, 0, detune): y += signal.sawtooth(2 * np.pi * f * (1 + dt) * t_ + rng.random() * 6) / 3
    return lpf(y, cutoff) * gain_curve

music = buf(); fx = buf(); door_b = buf(); voice = buf(); talk = buf(); outside = buf()
# lullaby motif (A minor) over the setup
motif = [(69, 0), (72, .75), (76, 1.5), (74, 2.25), (72, 3.0), (71, 3.75), (69, 4.5), (64, 5.6)]
for rep_i, t0 in enumerate([.6, 6.9]):
    for n, dt in motif: place(music, t0 + dt, tine(NOTE(n + 12)), .55, pan=-.2 + .05 * (n - 70))
for n, dt in [(69, 0), (72, .8), (76, 1.6)]: place(music, 13.4 + dt, tine(NOTE(n + 12)), .45, pan=.1)
# low pad: A minor, fades after the door locks, returns as tension
taken = C['taken']
g_pad = np.interp(t_, [0, 1.5, C['door_close'], C['door_close'] + 3, L['d2']['start'], L['m2']['start'], taken - .02, taken, END], [0, .05, .05, .025, .03, .07, .11, 0, 0])
music[:, 0] += pad([NOTE(45), NOTE(52), NOTE(57)], g_pad); music[:, 1] += pad([NOTE(45), NOTE(52), NOTE(57)], g_pad, .004)
# tension ostinato: low pulses getting faster from the first knock to the moment she is taken
pt = C['knock1'][0] + 1.2
while pt < taken - .1:
    k = (pt - C['knock1'][0]) / (taken - C['knock1'][0]); d = tt(.5)
    s = np.sin(2 * np.pi * np.cumsum(NOTE(33) * (1 + .3 * np.exp(-d * 25))) / SR) * np.exp(-d / .18)
    place(music, pt, lpf(s, 250), .18 + .4 * k); pt += 60 / (58 + 70 * k)
# high glassy cluster rising under the pleading, cut dead at 'taken'
gl = np.interp(t_, [0, L['m2']['start'], taken - .02, taken, END], [0, 0, .03, 0, 0])
glass = (np.sin(2 * np.pi * NOTE(88) * t_) + np.sin(2 * np.pi * NOTE(89) * 1.001 * t_)) * gl
music[:, 0] += glass; music[:, 1] += glass * .8
# false relief: after 'moth' the lullaby starts again...
for n, dt in [(69, 0), (72, .55), (76, 1.1)]: place(music, L['m4']['end'] + .35 + dt, tine(NOTE(n + 12)), .5)
# ...and goes wrong when the door opens
ws = C['door_open'] + .2
for n, dt in [(74, 0), (73, .9), (70, 1.8)]: place(music, ws + dt, tine(NOTE(n + 12) * .985), .4)
g_dread = np.interp(t_, [0, C['door_open'], C['face_turn'], C['black'], C['black'] + .02, END], [0, 0, .07, .1, 0, 0])
dread = pad([NOTE(34), NOTE(35), NOTE(41)], g_dread, .006, 500); music[:, 0] += dread; music[:, 1] += dread
# last line: the lullaby, slow and detuned, final note rings into black
for n, dt in [(69, 0), (72, 1.0), (76, 2.0), (75, 3.1)]: place(music, L['n6']['start'] + .3 + dt, tine(NOTE(n + 12) * .97, 3.5, .7), .45)
place(music, C['black'] + .35, tine(NOTE(69 + 12) * .96, 3.0, .5), .5)

# ---------------- effects (each one is a story beat) ----------------
place(door_b, C['door_close'] - .02, door_close(), .55, pan=.35)
place(door_b, C['bolt_lock'] - .12, deadbolt(True), .9, pan=.35)
for b in C['bell']: place(outside, b, lpf(bell(196), 2500), .16)
for i, k in enumerate(C['knock1']): place(door_b, k, knock(1.0, i), .9, pan=.3)
for i, k in enumerate(C['knock2']): place(door_b, k, knock(1.15, 10 + i), 1.0, pan=.3)
for i, k in enumerate(C['pound1']): place(door_b, k, knock(1.8, 20 + i), 1.1, pan=.3); place(door_b, k + .01, rattle(.2, 1, i), 1, pan=.3)
for i, k in enumerate(C['pound2']): place(door_b, k, knock(2.2, 30 + i), 1.2, pan=.3); place(door_b, k + .01, rattle(.22, 1.2, 9 + i), 1, pan=.3)
place(door_b, taken - .05, slam(1.0), 1.0, pan=.3); place(door_b, taken - .03, rattle(.5, 1.6, 40), 1, pan=.3); place(fx, taken - .02, bulb_pop(), .6, pan=.5)
for i, k in enumerate(C['soft']): place(door_b, k, knock(.5, 50 + i), .35, pan=.3)
place(door_b, C['bolt_unlock'] - .12, deadbolt(False), .8, pan=.35)
place(door_b, C['door_open'], creak(1.3, .8, 3), .7, pan=.3)
place(fx, C['face_turn'] + .05, slam(.6) * .6, 1.0); place(fx, C['face_turn'] + .07, screech(1.1, .35), 1.0)
place(outside, C['door_shut'] - .05, lpf(door_close(), 1500), .7, pan=-.2)

# ---------------- voices ----------------
def load(i): v, vsr = sf.read(f'{VO_DIR}/{i}.wav'); return signal.resample_poly(v, SR, vsr)
THROUGH_DOOR = {'d2', 'd3', 'm2', 'm3', 'm5', 'm4'}
for l in vo['lines']:
    v = load(l['id']); i = l['id']; spk = l['spk']
    if spk == 'narr': place(voice, l['start'], v, 1.0)
    elif i in THROUGH_DOOR: place(talk, l['start'], lpf(hpf(v, 160), 2300) * 1.25, 1.0, pan=.25)
    elif spk == 'thing':
        env = np.abs(signal.hilbert(v)); wh = bp(rng.normal(0, 1, len(v)), 1500, 8000) * lpf(env, 40) * .4
        trem = 1 + .2 * np.sin(2 * np.pi * 8 * np.arange(len(v)) / SR); mix = v * trem * .9 + wh
        place(voice, l['start'], np.stack([mix * .92, mix], 1), 1.1)
    else: place(talk, l['start'], v, .95, pan={'dad': .15, 'mom': .1, 'kid': -.05}[spk])

# ---------------- mix ----------------
mixb = (verb(talk, IR_TINY, .08) + verb(door_b, IR_ROOM, .25) + verb(fx, IR_ROOM, .2) + verb(outside, IR_OUT, .5) * .8 + verb(music, IR_MUSIC, .35) * .9)
venv = lpf(np.abs(voice[:, 0]), 6); duck = (1 - .3 * np.clip(venv / (venv.max() * .2), 0, 1))[:, None]
master = voice * 1.15 + mixb * duck
master = np.tanh(master * 1.1) * .9
master /= np.abs(master).max() / .89
sf.write('final_audio4.wav', master.astype(np.float32), SR)
print('len', N / SR, 'peak', np.abs(master).max())
