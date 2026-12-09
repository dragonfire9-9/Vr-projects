"""Sound design for 'In This Town' v3 (The Count). Physically-inspired synthesis + convolution reverb, stereo."""
import json, numpy as np, soundfile as sf
from scipy import signal
SR = 44100
vo = json.load(open('vo3.json')); L = {l['id']: l for l in vo['lines']}
END = vo['total'] + 0.6
N = int(END * SR)
rng = np.random.default_rng(11)
t_ = np.arange(N) / SR

def buf(): return np.zeros((N, 2))
def place(b, t, sig, g=1.0, pan=0.0):
    sig = np.asarray(sig, dtype=float)
    if sig.ndim == 1: sig = np.stack([sig * np.sqrt((1 - pan) / 2) * 1.414, sig * np.sqrt((1 + pan) / 2) * 1.414], 1)
    i = int(t * SR); j = 0
    if i < 0: j = -i; i = 0
    n = min(len(sig) - j, N - i)
    if n > 0: b[i:i + n] += sig[j:j + n] * g
def tt(d): return np.arange(int(d * SR)) / SR
def bp(x, lo, hi, order=2): s = signal.butter(order, [lo, hi], 'bandpass', fs=SR, output='sos'); return signal.sosfilt(s, x)
def lpf(x, f, order=2): s = signal.butter(order, f, 'low', fs=SR, output='sos'); return signal.sosfilt(s, x, axis=0)
def hpf(x, f, order=2): s = signal.butter(order, f, 'high', fs=SR, output='sos'); return signal.sosfilt(s, x, axis=0)
def reson(x, f, q):  # resonant peak filter
    b, a = signal.iirpeak(f, q, fs=SR); return signal.lfilter(b, a, x)

def make_ir(dur, decay, bright=6000, predelay=0.01, seed=0):
    r = np.random.default_rng(seed); n = int(dur * SR)
    ir = np.zeros((n, 2))
    for c in range(2):
        noise = r.normal(0, 1, n) * np.exp(-np.arange(n) / (SR * decay))
        ir[:, c] = lpf(noise, bright)
    pd = int(predelay * SR); ir = np.vstack([np.zeros((pd, 2)), ir])
    ir[0] += 0  # dry handled separately
    return ir / np.sqrt((ir ** 2).sum() / 2)
IR_ROOM = make_ir(1.0, 0.22, 5000, 0.008, 1)
IR_TINY = make_ir(0.18, 0.03, 6000, 0.004, 4)   # just a hint of space for dialogue
talk = np.zeros((N, 2))
IR_HOUSE = make_ir(2.2, 0.55, 2500, 0.03, 2)    # through the house / upstairs
IR_OUT = make_ir(5.0, 1.4, 4000, 0.06, 3)       # outdoor town
def verb(b, ir, wet):
    out = np.zeros_like(b)
    for c in range(2): out[:, c] = signal.fftconvolve(b[:, c], ir[:, c])[:N]
    return b + out * wet

# ---------- buses ----------
dry = buf(); room = buf(); house = buf(); outdoor = buf(); voice = buf()

# ---------- source models ----------
BELL_PARTIALS = [(0.5, 1.0, 9), (1.0, .8, 6), (1.19, .6, 4), (1.5, .45, 3.2), (2.0, .55, 2.6), (2.51, .3, 2), (2.66, .25, 1.8), (3.01, .2, 1.4), (4.16, .15, 1.0), (5.43, .1, .7), (6.8, .06, .5)]
def bell(f0=196, dur=9.0):
    d = tt(dur); s = np.zeros(len(d))
    for r, a, dec in BELL_PARTIALS:
        for det in (0, 0.0025):  # slight beating from asymmetry
            s += a * 0.5 * np.sin(2 * np.pi * f0 * r * (1 + det) * d + rng.random() * 6) * np.exp(-d / dec)
    strike = bp(rng.normal(0, 1, len(d)), 1500, 6000) * np.exp(-d / 0.01) * 0.8
    return (s + strike) * np.minimum(1, d / 0.002)
def wood_creak(dur=0.9, f=1.0, seed=0):
    r = np.random.default_rng(seed); d = tt(dur); x = np.zeros(len(d))
    # stick-slip: impulse train with jittery, slowly varying rate
    rate = (35 + 25 * np.sin(np.pi * d / dur) ** 2) * f
    ph = np.cumsum(rate / SR); idx = np.where(np.diff(np.floor(ph)) > 0)[0]
    x[idx] = r.uniform(.4, 1, len(idx))
    y = sum(reson(x, fr * f, q) * g for fr, q, g in [(190, 8, 1), (430, 10, .7), (880, 12, .45), (1650, 14, .25)])
    return y * np.hanning(len(d)) * 0.5
def tick(hi=True):
    d = tt(0.12); x = np.zeros(len(d)); x[0] = 1; x[30:34] = .4
    y = reson(x, 2600 if hi else 2100, 18) + 0.6 * reson(x, 5200 if hi else 4300, 25) + 0.4 * reson(x, 900, 6)
    return y * np.exp(-d / .02) * .35
def footstep_wood(g=1.0):
    d = tt(0.35); thump = np.sin(2 * np.pi * np.cumsum(90 * np.exp(-d * 25) + 70) / SR) * np.exp(-d / .05)
    return (thump + reson(rng.normal(0, 1, len(d)) * np.exp(-d / .01), 300, 4) * .3) * g
def switch_click():
    d = tt(0.08); x = np.zeros(len(d)); x[0] = 1; x[int(.012 * SR)] = .7
    return (reson(x, 3200, 10) + reson(x, 1200, 5) * .5) * np.exp(-d / .015) * .6
def breath(inhale=True, dur=1.2, shaky=False, g=1.0):
    d = tt(dur); n = rng.normal(0, 1, len(d))
    env = np.sin(np.pi * d / dur) ** (1.6 if inhale else 1.0)
    if shaky: env *= 1 + .5 * np.sign(np.sin(2 * np.pi * 7 * d)) * (np.sin(np.pi * d / dur) > .2)
    y = bp(n, 500 if inhale else 300, 3500 if inhale else 2000) * env
    return y * .18 * g
def bone_crack(g=1.0):
    d = tt(0.25); x = np.zeros(len(d)); k = 0
    for _ in range(rng.integers(3, 7)): k += int(rng.uniform(.004, .03) * SR); x[min(k, len(x) - 1)] = rng.uniform(.5, 1)
    y = reson(x, rng.uniform(1800, 3200), 6) + reson(x, rng.uniform(500, 900), 4) * .6 + bp(x, 3000, 9000) * 2
    return y * np.exp(-d / .06) * g
def stretch_squelch(dur=1.5, g=1.0):
    d = tt(dur); n = rng.normal(0, 1, len(d)); f = 300 + 500 * d / dur
    y = np.zeros(len(d))
    for i in range(0, len(d), 2048):
        seg = slice(i, min(i + 4096, len(d))); y[seg] += bp(n[seg], f[i] * .7, f[i] * 1.6)[:len(y[seg])] * np.hanning(len(y[seg]))
    return y * np.sin(np.pi * d / dur) * .25 * g
def heartbeat_at(t, g=1.0):
    for off, gg in ((0, 1), (.17, .65)):
        d = tt(.3); s = np.sin(2 * np.pi * np.cumsum(60 * np.exp(-d * 18) + 38) / SR) * np.exp(-d / .07)
        place(dry, t + off, lpf(s, 200), g * gg)
def impact(g=1.0):
    d = tt(3.0); sub = np.sin(2 * np.pi * np.cumsum(70 * np.exp(-d * 4) + 28) / SR) * np.exp(-d / .7)
    crack = hpf(rng.normal(0, 1, len(d)), 2000) * np.exp(-d / .04)
    body = lpf(rng.normal(0, 1, len(d)), 400) * np.exp(-d / .25)
    return np.tanh((sub * 1.4 + crack * .6 + body * 1.2) * 1.5) * g
def screech(dur=1.2, g=1.0):  # bowed string cluster
    d = tt(dur); y = np.zeros(len(d))
    for f in (622, 659, 698, 932, 988):
        ph = 2 * np.pi * np.cumsum(f * (1 + .006 * np.sin(2 * np.pi * 6.3 * d + f))) / SR; y += signal.sawtooth(ph) * .2
    y = bp(y, 400, 6000) * np.minimum(1, d / .03) * np.exp(-d / (dur * .5))
    return y * g

# ---------- timeline (mirrors index.html) ----------
S = dict(A=0, B=L['n2']['start'] - .3, C=L['n3']['start'] - .5, D=L['n5']['start'] - .3, E=L['n6']['start'] - .25, F=L['n7']['start'] - .9,
         G=L['d1']['start'] - .5, Hs=L['d4']['start'] - 1.4, I=L['n8']['start'] - .4, J=L['w1']['start'] - .4, K=L['n10']['start'] - .3,
         Lh=L['n11']['start'] - .3, M=L['x1']['start'] - 1.4, N=L['x1']['end'] + .5, Z=L['x1']['end'] + 1.0)
BELL1 = [1.0, 3.7, 6.4]; BELL2 = [L['n7']['start'] - .4, L['n7']['end'] + .4]
inside = lambda t: S['C'] <= t < S['F'] or S['G'] <= t < S['Z']

# outdoor ambience: wind (two bands, slow gusts) + distant dog-free night
wind = np.stack([lpf(rng.normal(0, 1, N), 500), lpf(rng.normal(0, 1, N), 500)], 1)
gust = (.5 + .5 * np.sin(t_ * .4) * np.sin(t_ * .17 + 1))[:, None]
wind *= gust / np.abs(wind).max()
in_mask = np.array([inside(x) for x in t_[::441]]); in_mask = np.repeat(in_mask, 441)[:N].astype(float)
in_s = np.convolve(in_mask, np.ones(4410) / 4410, 'same')[:, None]  # smooth transitions
amb_out = wind * (1 - in_s) * .5 + lpf(wind, 250) * in_s * .35   # muffled wind through walls indoors
roomtone = lpf(rng.normal(0, 1, (N, 2)), 180) * .05 * in_s
place(dry, 0, amb_out + roomtone)

# bells (outdoor reverb; muffled & distant when heard from inside)
for b in BELL1: place(outdoor, b, bell(196, 7), .17)
for b in BELL2: place(outdoor, b, bell(196, 7), .2)
# last bell, far away after the cut to black
place(house, S['Z'] + .9, lpf(bell(196, 7), 1200), .3)

# living room: clock tick-tock synced with pendulum (extremes at integer seconds)
for k in range(int(S['C']), int(S['Z'])):
    if S['F'] - .5 <= k < S['G']: continue
    tick_g = .5 if (S['G'] < k < S['I']) else .32  # louder during the silence
    place(room, k + .0, tick(k % 2 == 0), tick_g, pan=-.4)
# lamp switch-off
place(room, L['n4']['start'] + .15, switch_click(), .8, pan=.5)
# family shuffling into place / footsteps before standing still
for i, x in enumerate([S['C'] + .1, S['C'] + .55, S['C'] + 1.0]): place(room, x, footstep_wood(.35), 1, pan=-.2 + i * .2)
# house settling creaks during the long silence and after 'four'
place(room, L['d3']['end'] + 1.0, wood_creak(1.1, .9, 1), .5, pan=.6)
place(house, L['d4']['start'] - .6, wood_creak(1.4, .7, 2), .7, pan=-.7)        # a step upstairs before 'four'
place(house, L['d4']['end'] + .9, wood_creak(1.2, .75, 3), .6, pan=-.7)
# kid breathing: calm in D, shaky after 'four'
for x in (S['D'] + .2, S['E'] + .6): place(room, x, breath(True, 1.1), .6)
t = L['d4']['end'] + .4
while t < S['Lh'] + 6:
    if not (L['w1']['start'] - .2 < t < L['w1']['end']):
        place(dry, t, breath(True, .9, True, 1.2), .9); place(dry, t + 1.0, breath(False, .8, True, 1.0), .7)
    t += 2.1
# heartbeat creeping in from the silence to the reveal
hb = L['d3']['end'] + .5
while hb < S['N']:
    k = (hb - L['d3']['end']) / (S['N'] - L['d3']['end']); heartbeat_at(hb, .35 + .65 * k); hb += 60 / (62 + 70 * k)
# fingers growing: bone cracks + squelch
for x in np.linspace(L['n11']['start'] + .2, S['M'] + .8, 11): place(dry, x + rng.uniform(-.08, .08), bone_crack(.5), 1, pan=.35)
place(dry, L['n11']['start'] + .3, stretch_squelch(2.6, 1.2), 1, pan=.3)
place(dry, L['n12']['start'], stretch_squelch(2.4, 1.4), 1, pan=.1)
for x in (L['n12']['end'] + .3, L['n12']['end'] + 1.2, S['M'] + .6): place(dry, x, bone_crack(.9), 1, pan=-.1)  # neck cracks
place(room, L['n12']['end'] + .5, wood_creak(1.6, 1.3, 7), .5, pan=.2)
# the scare
place(dry, S['N'] - .02, impact(1.0)); place(dry, S['N'], screech(1.1, .5))

# ---------- music: a cold low drone that only swells near the end ----------
dr = (np.sin(2 * np.pi * 49 * t_) + .5 * np.sin(2 * np.pi * 49.4 * t_) + .3 * np.sin(2 * np.pi * 73.4 * t_ + np.sin(t_ * .3)))
dr = lpf(dr, 300)
dg = np.interp(t_, [0, S['F'], S['G'], L['d3']['end'], S['Hs'] + 1, S['I'], S['Lh'], S['M'], S['N'] - .3, S['N'] - .01, END],
                  [.05, .05, .07, .0, .0, .08, .12, .22, .32, .0, .0])
place(dry, 0, np.stack([dr * dg, dr * dg], 1) * .5)
# high glassy tone rising under the reveal
glass = np.sin(2 * np.pi * np.cumsum(np.interp(t_, [S['Lh'], S['N']], [880, 1320])) / SR) * np.interp(t_, [0, S['Lh'], S['N'] - .05, S['N'], END], [0, 0, .05, 0, 0])
place(dry, 0, np.stack([glass, glass * .8], 1))

# ---------- voices ----------
import soundfile as _sf
def load(id):
    v, vsr = _sf.read(f'../tts/v3/{id}.wav'); return signal.resample_poly(v, SR, vsr)
for l in vo['lines']:
    v = load(l['id']); spk = l['spk']
    if spk == 'narr': place(voice, l['start'], v, 1.0)
    elif spk in ('dad', 'kid') or (spk == 'mom' and l['id'] != 'd4'):
        pan = {'dad': -.35, 'kid': 0, 'mom': .35}[spk]; g = .55 if l['id'] == 'w1' else .9
        if l['id'] == 'w1':  # whisper: thin + breathy
            v = hpf(v, 250)
        place(talk, l['start'], v, g, pan)
    elif l['id'] == 'd4':  # mom, upstairs, through the ceiling
        place(talk, l['start'], lpf(hpf(v, 200), 1800), .75, pan=-.5)  # muffled through the ceiling, not echoey
    elif spk == 'thing':  # distorted mom right at the ear: pitched voice + raw whisper layer, slight tremolo
        env = np.abs(signal.hilbert(v)); wh = bp(rng.normal(0, 1, len(v)), 1500, 8000) * lpf(env, 40) * .45
        trem = 1 + .25 * np.sin(2 * np.pi * 9 * np.arange(len(v)) / SR)
        mix = (v * trem * .9 + wh); place(dry, l['start'], np.stack([mix * .9, mix], 1), 1.25)

# ---------- reverbs & master ----------
mixb = dry + verb(talk, IR_TINY, .08) + verb(room, IR_ROOM, .3) + verb(house, IR_HOUSE, .9) + verb(outdoor, IR_OUT, .5) * (1 - .8 * in_s)
# duck ambience/sfx a little under narration
venv = lpf(np.abs(voice[:, 0]), 6); duck = (1 - .35 * np.clip(venv / (venv.max() * .2), 0, 1))[:, None]
master = voice * 1.15 + mixb * duck
# hard silence after the cut except the distant bell
# after the cut to black: everything drops except a far bell
fade = np.interp(t_, [0, S['Z'] - .02, S['Z'] + .05, END], [1, 1, .25, .25])[:, None]
master = voice * 1.15 * fade + mixb * duck * fade
master = np.tanh(master * 1.15) * .92
sf.write('final_audio3.wav', master.astype(np.float32), SR)
print('len', N / SR, 'peak', np.abs(master).max())
