import json, numpy as np, soundfile as sf
SR = 44100
vo = json.load(open('vo.json')); L = {l['id']: l for l in vo['lines']}
END = vo['total'] + 2.2
N = int(END * SR) + SR
mus = np.zeros(N); sfx = np.zeros(N); amb = np.zeros(N)
rng = np.random.default_rng(7)

def add(buf, t, sig, g=1.0):
    i = int(t * SR)
    if i < 0: sig = sig[-i:]; i = 0
    n = min(len(sig), N - i)
    if n > 0: buf[i:i + n] += sig[:n] * g
def env(n, d): return np.exp(-np.arange(n) / (SR * d))
def tt(d): return np.arange(int(d * SR)) / SR
def lp(x, a):  # one-pole lowpass, a in (0,1): smaller = darker
    y = np.empty_like(x); acc = 0.0
    for i in range(len(x)): acc += a * (x[i] - acc); y[i] = acc
    return y
def lpf(x, k):  # cheap moving-average lowpass
    return np.convolve(x, np.ones(k) / k, 'same')

# ---- timeline (mirrors index.html) ----
T = dict(s1=0, s2=L['inside']['start'] - .1, s3=L['lock']['start'] - .15, s4=L['blinds']['start'] - .1, s5=L['kids']['start'] - .15,
         s6=L['grandma']['start'] - .2, s7=L['rumor']['start'] - .3, s7b=L['look']['start'] - .25, s8=L['except']['start'] - .35,
         s9=L['huss1']['start'] - .2, s10=L['night1']['start'] - .2, s11=L['night2']['start'] - .15, s12=L['night3']['start'] - .1,
         s13=L['tonight']['start'] - .4, s14=L['play']['start'] - .3, s15=L['undef']['start'] - .15)
SCARE = L['stop']['end'] + 1.15
stopT = L['stop']['start'] + 0.9

# ---- sound makers ----
def thud(g=1.0, dark=False):
    d = tt(0.3); f = 110 * np.exp(-d * 9) + 55
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * env(len(d), 0.07) + rng.normal(0, 1, len(d)) * env(len(d), 0.006) * 0.5
    if dark: s = lpf(s, 12)
    return s * g
def click(g=1.0, f=2500):
    d = tt(0.06); return (np.sin(2 * np.pi * f * d) * 0.5 + rng.normal(0, 1, len(d))) * env(len(d), 0.004) * g
def door_slam(g=1.0):
    d = tt(0.7); s = np.sin(2 * np.pi * np.cumsum(70 * np.exp(-d * 6) + 40) / SR) * env(len(d), 0.12) + lpf(rng.normal(0, 1, len(d)), 6) * env(len(d), 0.03)
    return s * g
def rattle(dur, g=0.4):
    d = tt(dur); s = rng.normal(0, 1, len(d)) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 28 * d))) * np.hanning(len(d)); return lpf(s, 3) * g
def creak(g=0.25, f0=520):
    d = tt(0.55); f = f0 + 140 * np.sin(np.pi * d / 0.55)
    s = np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) * (0.6 + 0.4 * np.sin(2 * np.pi * 37 * d)); return lpf(s, 5) * np.hanning(len(d)) * g
def tick(g=0.18): d = tt(0.03); return rng.normal(0, 1, len(d)) * env(len(d), 0.003) * g
def boom(g=1.0, dur=2.5):
    d = tt(dur); s = np.sin(2 * np.pi * np.cumsum(60 * np.exp(-d * 1.5) + 32) / SR) * env(len(d), dur / 4)
    s += lpf(rng.normal(0, 1, len(d)), 40) * env(len(d), 0.3) * 2; return np.tanh(s * 1.5) * g
def piano(f, dur=3.0, g=0.25):
    d = tt(dur); s = sum(np.sin(2 * np.pi * f * h * d) / (h ** 1.6) * np.exp(-d * (1.2 + h * 0.6)) for h in range(1, 7))
    s *= np.minimum(1, d / 0.005); return s * g
def sting(g=1.0):
    d = tt(2.2); fs = [233.1, 246.9, 349.2, 370.0, 466.2, 493.9]
    s = sum(np.sign(np.sin(2 * np.pi * f * d + i)) * 0.15 for i, f in enumerate(fs)); s = lpf(s, 4) * env(len(d), 0.7)
    s += rng.normal(0, 1, len(d)) * env(len(d), 0.25) * 0.8
    s += np.sin(2 * np.pi * np.cumsum(90 * np.exp(-d * 3) + 30) / SR) * env(len(d), 0.6) * 1.2
    return np.tanh(s * 2) * g
def heartbeat(t0, t1, bpm0=70, bpm1=130, g=0.8):
    t = t0
    while t < t1:
        k = (t - t0) / max(1e-6, t1 - t0); bpm = bpm0 + (bpm1 - bpm0) * k
        for off, gg in ((0, 1), (0.16, 0.7)):
            d = tt(0.25); s = np.sin(2 * np.pi * np.cumsum(55 * np.exp(-d * 10) + 35) / SR) * env(len(d), 0.06)
            add(sfx, t + off, s, g * gg * (0.5 + 0.5 * k))
        t += 60 / bpm
def buzzer(g=0.5):
    d = tt(1.3); s = np.sign(np.sin(2 * np.pi * 220 * d)) + np.sign(np.sin(2 * np.pi * 277 * d)) * 0.6
    return lpf(s, 6) * np.minimum(1, d / 0.01) * np.minimum(1, (1.3 - d) / 0.05) * g
def whoosh(g=0.3, rev=False):
    d = tt(0.6); s = lpf(rng.normal(0, 1, len(d)), 20) * np.hanning(len(d)) ** 2
    if rev: s = s * np.linspace(0, 1, len(d)) ** 2
    return s * g * 3
def swish(g=0.4):
    d = tt(0.35); return lpf(rng.normal(0, 1, len(d)), 3) * np.hanning(len(d)) * g
def squeak(g=0.2):
    d = tt(0.12); f = 2200 + 900 * np.sin(np.pi * d / 0.12); return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.hanning(len(d)) * g
def flicker_val(t, intensity):
    a = np.sin(t * 37.1) * np.sin(t * 13.7 + 1.3) * np.sin(t * 5.3)
    return 0.15 if a > 0.55 - 0.3 * intensity else 1.0

# ---- ambience: wind everywhere, crickets outdoors at night ----
wind = lpf(rng.normal(0, 1, N), 60); wind /= np.abs(wind).max()
wmod = 0.55 + 0.45 * np.sin(np.arange(N) / SR * 0.35) * np.sin(np.arange(N) / SR * 0.13 + 1)
amb += wind * wmod * 0.35
def crickets(t0, t1, g=0.035):
    t = t0; r = np.random.default_rng(3)
    while t < t1:
        d = tt(0.14); s = np.sin(2 * np.pi * (4200 + r.random() * 400) * d) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 48 * d)))
        add(amb, t, s * np.hanning(len(d)), g); t += 0.32 + r.random() * 0.25
crickets(T['s2'] + 1.5, T['s3']); crickets(T['s5'], T['s6']); crickets(T['s8'], stopT)
# indoor: muffle wind during grandma room
i0, i1 = int(T['s6'] * SR), int(T['s7'] * SR); amb[i0:i1] *= 0.3

# ---- music: sparse dark piano (A minor), then drones ----
notes = [(T['s1'] + 0.6, [110.0, 164.8, 261.6]), (T['s2'] + 0.4, [98.0, 146.8, 246.9]), (T['s4'] - 0.2, [87.3, 130.8, 220.0]),
         (T['s5'] + 0.3, [82.4, 123.5, 207.7]), (T['s6'] + 0.3, [110.0, 164.8, 261.6, 329.6]), (T['s7'] + 0.2, [103.8, 155.6, 233.1])]
for t, fs in notes:
    for i, f in enumerate(fs): add(mus, t + i * 0.18, piano(f, 3.5, 0.22))
# music box melody (high, detuned) over the grandma scene
for i, f in enumerate([659.3, 587.3, 523.3, 493.9, 440.0, 493.9, 523.3]):
    add(mus, T['s6'] + 0.4 + i * 0.42, piano(f * 1.003, 1.2, 0.08))
# low drone from the rumor onward, swelling in the climax
dd = np.arange(N) / SR
drone = (np.sin(2 * np.pi * 55 * dd) + 0.6 * np.sin(2 * np.pi * 55.7 * dd) + 0.4 * np.sin(2 * np.pi * 82.4 * dd + np.sin(dd * 0.7)))
dgain = np.interp(dd, [0, T['s7'], T['s7'] + 2, T['s8'], T['s8'] + .3, T['s12'], T['s13'], SCARE - 0.9, SCARE - 0.89, T['s14'], T['s15'], END],
                      [0, 0, .12, .12, .05, .1, .2, .35, 0, .18, .1, 0])
mus += drone * dgain
# high eerie tone rising before the scare
rise = np.sin(2 * np.pi * np.cumsum(np.interp(dd, [stopT, SCARE - 0.9], [600, 1400])) / SR)
mus += rise * np.interp(dd, [0, stopT, SCARE - 0.95, SCARE - 0.9, END], [0, 0, 0.06, 0, 0])

# ---- per-shot sfx ----
# s2: footsteps & doors
for k in range(12): add(sfx, T['s2'] + 0.2 + k * 0.22, thud(0.12, True))
add(sfx, T['s2'] + 2.45, door_slam(0.6)); add(sfx, T['s2'] + 2.75, door_slam(0.45))
# s3: three locks + porch light switch
for i in range(3): add(sfx, T['s3'] + 0.25 + i * 0.42 + 0.1, click(0.6, 1800 + i * 300))
add(sfx, T['s3'] + 1.55, click(0.35, 3200))
# s4: blinds rattle + light off
add(sfx, T['s4'] + 0.7, rattle(0.6, 0.35)); add(sfx, T['s4'] + 1.75, click(0.3, 3000))
# s5: swing creaks
t = T['s5'] + 0.3
while t < T['s6']: add(sfx, t, creak(0.22)); t += np.pi / 2.4
# s6: clock ticks
t = T['s6'] + 0.2
while t < T['s7']: add(sfx, t, tick()); t += 1.0
# s7: lone ball bouncing closer down the road
t = T['s7']
while t < T['s7b']:
    p = (t - T['s7']) / (T['s7b'] - T['s7']); add(sfx, t, thud(0.15 + 0.6 * p, p < 0.5)); t += 0.62
# s7b: blinds snap shut, light off
add(sfx, T['s7b'] + 0.6, rattle(0.15, 0.6)); add(sfx, T['s7b'] + 0.85, click(0.35, 2800))
# s8: hit on "except me"
add(sfx, T['s8'], boom(0.55, 2.0)); add(sfx, T['s8'] - 0.5, whoosh(0.25, True))
# s9: the three huss bounces, punchy
huss = [L['huss1']['start'] + .05, L['huss2']['start'] + .05, L['huss3']['start'] + .05]
for h in huss: add(sfx, h, thud(1.0)); add(sfx, h, boom(0.25, 0.6))
add(sfx, huss[2] + 1.0, thud(0.6))
# s10: squeak, swish
add(sfx, T['s10'] + 0.35, squeak()); add(sfx, T['s10'] + 1.65, swish(0.45))
# s11/s12 dribbles
for a, b in (('s11', 's12'), ('s12', 's13')):
    t = T[a]
    while t < T[b]: add(sfx, t, thud(0.55)); t += 0.62
# lamp buzz + flicker crackles s11..scare
for i in np.arange(T['s11'], SCARE, 1 / 60):
    v = flicker_val(i if i < T['s12'] else i + 3, 0.9 if i < T['s12'] else 0.3)
    if i >= stopT + 1.4: v = flicker_val(i, 1)
    if v < 0.5: add(sfx, i, click(0.12, 900))
buzz = np.sign(np.sin(2 * np.pi * 120 * dd)) * 0.02
sfx += lpf(buzz, 8) * ((dd > T['s11']) & (dd < SCARE - 0.9))
# s13: hero dribbles until he stops; then the OTHER ball keeps going (darker, echoey)
t = T['s13'] - 5
while t < stopT - 0.2:
    if t >= T['s13']: add(sfx, t, thud(0.55))
    t += 0.62
add(sfx, stopT - 0.05, thud(0.25, True))
t = T['s13'] - 5 + 0.31
while t < SCARE - 0.2:
    if t > stopT:
        s = thud(0.5, True); echo = np.zeros(len(s) + int(0.18 * SR)); echo[:len(s)] += s; echo[int(0.18 * SR):] += s * 0.35
        add(sfx, t, echo)
    t += 0.62
heartbeat(stopT + 0.3, SCARE - 0.9, 72, 140, 0.9)
add(sfx, SCARE, sting(1.0)); add(sfx, SCARE - 0.25, whoosh(0.5, True))
# s14: low tense pulses
t = T['s14']
while t < T['s15']: add(sfx, t, thud(0.18, True)); t += 0.8
# s15: final buzzer (the game is over) and title boom
add(sfx, L['undef']['end'] + 0.25, buzzer(0.35))
add(sfx, END - 1.5, boom(0.7, 2.5))

# ---- mix with ducking under the voice ----
v, vsr = sf.read('vo.wav'); v = np.interp(np.arange(int(len(v) * SR / vsr)) / SR, np.arange(len(v)) / vsr, v)
voice = np.zeros(N); voice[:len(v)] = v[:N]
venv = lpf(np.abs(voice), 4000); duck = 1 - 0.55 * np.clip(venv / (venv.max() * 0.25), 0, 1)
# silence the ambience during the blackout right before the scare
blk = (dd > SCARE - 0.9) & (dd < SCARE)
amb[blk] *= 0.1
mix = voice * 1.25 + (mus * 0.9 + amb * 0.7) * duck + sfx * (0.6 + 0.4 * duck)
mix = np.tanh(mix * 1.1) * 0.9
mix = mix[:int(END * SR)]
sf.write('final_audio.wav', np.stack([mix, mix], 1).astype(np.float32), SR)
print('audio', len(mix) / SR)
