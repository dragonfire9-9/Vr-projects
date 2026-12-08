"""Synthesizes every sound effect, voice babble and music track, then writes sounds.json.

Pure DSP (numpy/scipy), seeded, encoded to Ogg Vorbis with ffmpeg. Positional sounds are mono;
music is streamed stereo.
"""
import json, math, os, subprocess, sys, tempfile, wave
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'nightmarestorm')
SR = 44100
MSR = 32000

# ------------------------------------------------------------------ primitives

def T(d, sr=SR):
    return np.arange(int(d * sr)) / sr

def rng(s):
    return np.random.default_rng(s)

def noise(d, s=0, sr=SR):
    return rng(s).uniform(-1, 1, int(d * sr))

def brown(d, s=0, sr=SR):
    x = np.cumsum(rng(s).normal(0, 1, int(d * sr)))
    x = x - np.convolve(x, np.ones(2001) / 2001, 'same')
    return x / (np.max(np.abs(x)) + 1e-9)

def filt(x, kind, f, sr=SR, order=2):
    nyq = sr / 2
    if kind == 'band':
        lo, hi = max(10, f[0]) / nyq, min(nyq * 0.99, f[1]) / nyq
        sos = butter(order, [lo, hi], 'bandpass', output='sos')
    else:
        sos = butter(order, min(0.99, f / nyq), 'lowpass' if kind == 'low' else 'highpass', output='sos')
    return sosfilt(sos, x)

lp = lambda x, f, sr=SR: filt(x, 'low', f, sr)
hp = lambda x, f, sr=SR: filt(x, 'high', f, sr)
bp = lambda x, lo, hi, sr=SR: filt(x, 'band', (lo, hi), sr)

def env(n, a=0.01, r=0.3, sr=SR, curve=2.0, hold=0.0):
    t = np.arange(n) / sr
    e = np.minimum(1, t / max(a, 1e-4))
    rel_start = a + hold
    e = np.where(t > rel_start, np.exp(-(t - rel_start) / max(r, 1e-4) * curve) * 1.0, e)
    return e

def fade(x, fi=0.01, fo=0.05, sr=SR):
    n = len(x)
    a = np.ones(n)
    k = int(fi * sr); m = int(fo * sr)
    if k: a[:k] = np.linspace(0, 1, k)
    if m: a[-m:] *= np.linspace(1, 0, m)
    return x * a

def osc(freq, d, shape='sin', sr=SR, phase=0.0):
    n = int(d * sr)
    f = np.full(n, freq) if np.isscalar(freq) else freq[:n]
    ph = 2 * np.pi * np.cumsum(f) / sr + phase
    if shape == 'sin': return np.sin(ph)
    if shape == 'saw': return 2 * ((ph / (2 * np.pi)) % 1) - 1
    if shape == 'sqr': return np.sign(np.sin(ph))
    if shape == 'tri': return 2 * np.abs(2 * ((ph / (2 * np.pi)) % 1) - 1) - 1

def glide(f0, f1, d, sr=SR, curve=1.0):
    t = np.linspace(0, 1, int(d * sr)) ** curve
    return f0 * (f1 / f0) ** t

def reverb(x, mix=0.3, size=1.5, sr=SR, s=0, damp=3000):
    n = int(size * sr)
    ir = rng(s + 999).normal(0, 1, n) * np.exp(-np.arange(n) / sr * (6.0 / size))
    ir = lp(ir, damp, sr)
    dry = np.concatenate([x, np.zeros(n)])
    wet = fftconvolve(x, ir)
    wet = np.concatenate([wet, np.zeros(max(0, len(dry) - len(wet)))])[:len(dry)]
    wet = wet / (np.max(np.abs(wet)) + 1e-9) * (np.max(np.abs(x)) + 1e-9)
    return dry * (1 - mix) + wet * mix

def pad(x, d, sr=SR):
    return np.concatenate([x, np.zeros(int(d * sr))])

def mixat(base, x, at, sr=SR, gain=1.0):
    i = int(at * sr)
    if i >= len(base): return base
    j = min(len(base), i + len(x))
    base[i:j] += x[:j - i] * gain
    return base

def add(*xs):
    n = max(len(x) for x in xs)
    out = np.zeros(n)
    for x in xs:
        out[:len(x)] += x
    return out

def norm(x, peak=0.89):
    m = np.max(np.abs(x))
    return x / m * peak if m > 0 else x

def pluck(freq, d, sr=SR, s=0, bright=0.5):
    """Karplus-Strong string."""
    n = int(d * sr); p = max(2, int(sr / freq))
    buf = rng(s).uniform(-1, 1, p)
    out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % p]
        buf[i % p] = (buf[i % p] + buf[(i + 1) % p]) * 0.5 * (0.994 + 0.005 * bright)
    return out

def bell(freq, d, sr=SR, decay=2.0):
    t = T(d, sr)
    parts = [(1, 1), (2.76, 0.5), (5.4, 0.25), (8.93, 0.12), (0.5, 0.3)]
    out = sum(a * np.sin(2 * np.pi * freq * m * t) * np.exp(-t * decay * (1 + m * 0.3)) for m, a in parts)
    return out

def thump(f0, d=0.6, sr=SR, s=0):
    x = osc(glide(f0 * 2.5, f0, d, sr, 0.3), d, sr=sr) * env(int(d * sr), 0.002, d * 0.35, sr)
    x += lp(noise(d, s, sr), 800, sr) * env(int(d * sr), 0.001, 0.05, sr) * 0.4
    return x

def formant_voice(pitch, d, s=0, sr=SR, rough=0.0):
    """Wordless babble: glottal buzz through moving vowel formants."""
    r = rng(s)
    n = int(d * sr)
    vib = 1 + 0.03 * np.sin(2 * np.pi * 5 * T(d, sr)) + np.cumsum(r.normal(0, 0.0004, n))
    src = osc(pitch * vib, d, 'saw', sr) + rough * noise(d, s, sr)
    vowels = [(700, 1200), (400, 2000), (300, 900), (550, 1700), (350, 2300)]
    seg = sr // 7
    out = np.zeros(n)
    for k in range(0, n, seg):
        f1, f2 = vowels[r.integers(0, len(vowels))]
        chunk = src[k:k + seg]
        if len(chunk) < 64: break
        y = bp(chunk, f1 * 0.8, f1 * 1.25, sr) + 0.6 * bp(chunk, f2 * 0.85, f2 * 1.2, sr)
        e = np.sin(np.linspace(0, np.pi, len(chunk))) ** 0.7
        if r.random() < 0.15: e *= 0.1
        out[k:k + len(chunk)] = y * e
    return out

# ------------------------------------------------------------------ effects

def wind(s, d=8.0):
    x = brown(d, s)
    mod = 0.6 + 0.4 * np.sin(2 * np.pi * T(d) / d * 2 + s)
    y = bp(x, 200, 900) * mod + hp(noise(d, s), 3000) * 0.03 * mod
    return fade(y, 1.0, 1.5)

def wind_gust(s):
    d = 3.0
    y = bp(noise(d, s), 300, 1600) * np.sin(np.linspace(0, np.pi, int(d * SR))) ** 2
    return y

def mansion(s):
    d = 10.0
    y = lp(brown(d, s), 180) * 0.8 + osc(55, d) * 0.06 + osc(82.4, d) * 0.03
    y = mixat(y, creak(s + 5) * 0.4, 3.2)
    return fade(y, 1.5, 2)

def creak(s):
    r = rng(s); d = 1.2 + r.random() * 0.6
    f = glide(180 + r.random() * 80, 120 + r.random() * 120, d, curve=0.7)
    am = (np.sin(2 * np.pi * np.cumsum(np.full(int(d * SR), 28 + r.random() * 20)) / SR) > 0.3).astype(float)
    y = osc(f, d, 'saw') * am
    y = bp(y, 300, 2400) * env(int(d * SR), 0.05, d * 0.5)
    return reverb(y, 0.25, 0.8, s=s)

def forest(s):
    d = 10.0
    y = lp(brown(d, s), 400) * 0.5
    r = rng(s)
    for k in range(5):  # distant, wrong birdcalls
        at = r.uniform(0.5, 8.5)
        f = glide(r.uniform(1800, 2600), r.uniform(900, 1400), 0.35)
        y = mixat(y, osc(f, 0.35) * env(int(0.35 * SR), 0.02, 0.1) * 0.12, at)
    return fade(reverb(y, 0.4, 2.5, s=s)[:int(d * SR)], 1.5, 2)

def whisper(s, d=2.5):
    y = hp(formant_voice(140, d, s, rough=3.0), 1200)
    y = hp(noise(d, s), 2500) * 0.3 * np.abs(y) / (np.max(np.abs(y)) + 1e-9) + y * 0.2
    return reverb(fade(y, 0.1, 0.4), 0.35, 1.5, s=s)

def drip(s):
    r = rng(s); d = 0.6
    y = osc(glide(r.uniform(900, 1400), r.uniform(2200, 3000), 0.08), 0.08) * env(int(0.08 * SR), 0.001, 0.03)
    return reverb(pad(y, 0.5), 0.5, 1.2, s=s)

def water(s):
    d = 6.0
    y = bp(noise(d, s), 200, 1400) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.3 * T(d))) * 0.4
    r = rng(s)
    for k in range(14):
        y = mixat(y, osc(glide(r.uniform(300, 700), r.uniform(700, 1200), 0.05), 0.05) * env(int(0.05 * SR), 0.002, 0.02) * 0.3, r.uniform(0, 5.8))
    return fade(y, 0.8, 1)

def choir(s, d=6.0, root=146.8, sr=SR):
    y = np.zeros(int(d * sr))
    for i, m in enumerate((1, 1.189, 1.498, 2.0)):
        for v in range(3):
            y += formant_voice(root * m * (1 + 0.004 * (v - 1)), d, s + i * 10 + v, sr) * 0.3
    y = lp(y, 2600, sr)
    return fade(reverb(y, 0.55, 3.0, sr, s=s)[:int(d * sr)], 1.2, 1.5, sr)

def rumble(s):
    d = 5.0
    y = lp(brown(d, s), 90) + osc(glide(38, 30, d), d) * 0.3
    return fade(y, 0.8, 1.5)

def storm_amb(s):
    d = 10.0
    y = bp(noise(d, s), 400, 5000) * 0.35 + lp(brown(d, s + 1), 150) * 0.5
    y = mixat(y, thunder(s + 3) * 0.5, 4.0)
    return fade(y, 1, 2)

def thunder(s):
    d = 5.0; r = rng(s)
    crack = hp(noise(0.25, s), 1500) * env(int(0.25 * SR), 0.001, 0.08)
    roll = lp(brown(d, s), 140) * env(int(d * SR), 0.15, 1.6, curve=1.5)
    y = mixat(roll * 1.2, crack, 0.0)
    for k in range(4):
        y = mixat(y, lp(noise(0.4, s + k), 400) * env(int(0.4 * SR), 0.01, 0.2) * 0.6, r.uniform(0.2, 2.5))
    return reverb(y, 0.4, 2.5, s=s)

def footsteps(s, n=4, heavy=False):
    r = rng(s); d = 0.55 * n + 0.5
    y = np.zeros(int(d * SR))
    for k in range(n):
        st = add(lp(noise(0.12, s + k), 500 if heavy else 900) * env(int(0.12 * SR), 0.002, 0.04), thump(70 if heavy else 110, 0.15, s=s + k) * 0.5)
        y = mixat(y, st, 0.1 + k * (0.55 + r.uniform(-0.05, 0.05)))
    return reverb(y, 0.3, 1.0, s=s)

def heartbeat(s):
    d = 1.1
    y = np.zeros(int(d * SR))
    y = mixat(y, thump(48, 0.25, s=s), 0.0); y = mixat(y, thump(42, 0.25, s=s) * 0.7, 0.28)
    return y

def clock(s):
    d = 4.0
    y = np.zeros(int(d * SR))
    for k in range(4):
        tick = bp(noise(0.03, s + k), 2000, 6000) * env(int(0.03 * SR), 0.0005, 0.008)
        tick += osc(1200 if k % 2 else 900, 0.03) * env(int(0.03 * SR), 0.0005, 0.01) * 0.3
        y = mixat(y, tick, k * 1.0)
    return reverb(y, 0.35, 1.5, s=s)

MB_SCALE = [0, 2, 3, 5, 7, 8, 11, 12]

def music_box(s, d=8.0, sr=SR, tune=None):
    r = rng(s)
    y = np.zeros(int(d * sr))
    tune = tune or [7, 3, 5, 2, 3, 0, -1, 0, 3, 7, 12, 11, 7, 8, 7, 3]
    step = d / (len(tune) + 2)
    for i, n in enumerate(tune):
        f = 523.25 * 2 ** (n / 12) * (1 - 0.006 * i / len(tune))   # the spring winds down: pitch sags
        y = mixat(y, bell(f, 1.6, sr, 3.5) * 0.3, i * step * (1 + i * 0.012), sr)
    return fade(reverb(y, 0.4, 2.0, sr, s=s)[:int(d * sr)], 0.01, 0.8, sr)

def hum(s):
    d = 6.0
    y = osc(60, d) * 0.5 + osc(120, d) * 0.25 + osc(180.5, d) * 0.1
    y *= 0.8 + 0.2 * np.sin(2 * np.pi * 0.2 * T(d))
    return fade(y, 1, 1)

def door_creak(s):
    y = creak(s) * 1.0
    y = mixat(pad(y, 0.6), thump(90, 0.4, s=s) * 0.8, len(y) / SR - 0.1)
    return y

def knock(s):
    y = np.zeros(int(2.2 * SR))
    for k, at in enumerate((0, 0.28, 0.56, 1.5)):
        kn = add(lp(noise(0.08, s + k), 1200) * env(int(0.08 * SR), 0.001, 0.02), thump(140, 0.15, s=s + k) * 0.7)
        y = mixat(y, kn, at)
    return reverb(y, 0.35, 1.2, s=s)

def sting(s):
    d = 3.0
    t = T(d)
    cl = sum(osc(f * (1 + 0.01 * i), d, 'saw') for i, f in enumerate((233, 247, 262, 277, 466, 494)))
    cl = bp(cl, 300, 5000) * env(len(t), 0.005, 1.2) * 0.4
    hit = thump(45, 1.0, s=s)
    y = mixat(cl, hit, 0)
    return reverb(y, 0.4, 2.0, s=s)

def silence_ring(s):
    d = 4.0
    y = osc(glide(6200, 5800, d), d) * env(int(d * SR), 0.5, 1.8, hold=1.0) * 0.3
    return y

def whisper_close(s):
    return whisper(s + 40, 1.6)

def distort(s):
    d = 2.0
    y = osc(glide(80, 30, d), d, 'saw') * 0.5 + bp(noise(d, s), 100, 2000) * 0.5
    y = np.tanh(y * 4) * env(int(d * SR), 0.2, 0.8)
    return reverb(y, 0.3, 1.5, s=s)

def creature_voice(s, pitch, d, rough=1.0, low=0, growl=0.0):
    y = formant_voice(pitch, d, s, rough=rough)
    if growl:
        y *= 1 + growl * np.sin(2 * np.pi * 32 * T(d))[:len(y)]
        y = np.tanh(y * 3)
    if low:
        y += lp(brown(d, s), low) * 0.6
    return reverb(fade(y, 0.02, 0.15), 0.3, 1.2, s=s)

def screech(s):
    d = 1.0
    f = glide(1800, 900, d) * (1 + 0.05 * np.sin(2 * np.pi * 40 * T(d)))
    y = np.tanh(osc(f, d, 'saw') * 2) + hp(noise(d, s), 2000) * 0.4
    return reverb(bp(y, 600, 7000) * env(int(d * SR), 0.01, 0.4), 0.3, 1.0, s=s)

def wail(s, d=2.5, base=520):
    f = glide(base, base * 0.6, d) * (1 + 0.02 * np.sin(2 * np.pi * 6 * T(d)))
    y = osc(f, d, 'sin') + 0.5 * osc(f * 2.01, d, 'sin') + 0.2 * hp(noise(d, s), 3000)
    return reverb(y * env(int(d * SR), 0.2, 1.0), 0.55, 2.5, s=s)

def click(s):
    y = np.zeros(int(0.6 * SR))
    for k in range(6):
        c = bp(noise(0.015, s + k), 2000, 7000) * env(int(0.015 * SR), 0.0005, 0.004)
        y = mixat(y, c, k * 0.07 + rng(s + k).uniform(0, 0.02))
    return y

def clank(s):
    y = add(bell(310 + rng(s).uniform(-30, 30), 0.8, decay=6) * 0.5, bp(noise(0.8, s), 800, 4000) * env(int(0.8 * SR), 0.001, 0.08))
    return reverb(y, 0.2, 0.8, s=s)

def death_fx(s):
    d = 2.0
    y = bp(noise(d, s), 200, 3000) * env(int(d * SR), 0.01, 0.6) + osc(glide(300, 60, d), d, 'saw') * env(int(d * SR), 0.01, 0.5) * 0.4
    return reverb(lp(y, 3000), 0.5, 2.0, s=s)

def laugh(s):
    d = 2.4
    y = np.zeros(int(d * SR))
    for k in range(6):
        y = mixat(y, formant_voice(260 - k * 12, 0.22, s + k, rough=0.6), 0.15 + k * 0.3)
    return reverb(y, 0.5, 2.5, s=s)

def roar(s, pitch=70, d=2.5, rough=2.0):
    y = creature_voice(s, pitch, d, rough=rough, low=200, growl=0.8)
    return y

def slam(s):
    y = add(thump(38, 1.2, s=s) * 1.2, lp(noise(1.2, s), 600) * env(int(1.2 * SR), 0.001, 0.3) * 0.6)
    return reverb(y, 0.4, 2.0, s=s)

def big_bell(s):
    return reverb(bell(98, 6, decay=0.5), 0.45, 3.5, s=s)

def boss_death(s):
    d = 6.0
    y = osc(glide(200, 25, d), d, 'saw') * env(int(d * SR), 0.05, 3.0) * 0.5
    y += lp(brown(d, s), 200) * env(int(d * SR), 0.1, 3.0)
    y = mixat(y, choir(s, 4.0) * 0.5, 1.5)
    return reverb(y, 0.5, 3.0, s=s)

def swing(s, low=400, high=3000, d=0.35):
    y = bp(noise(d, s), low, high) * np.sin(np.linspace(0, np.pi, int(d * SR))) ** 2
    return y

def compass_tick(s):
    return pad(add(bp(noise(0.02, s), 3000, 8000) * env(int(0.02 * SR), 0.0005, 0.005), osc(2400, 0.02) * env(int(0.02 * SR), 0.0005, 0.006) * 0.4), 0.05)

def static(s):
    d = 3.0
    y = bp(noise(d, s), 500, 6000) * (0.6 + 0.4 * (rng(s).random(int(d * SR)) > 0.97))
    y = mixat(y * 0.5, hp(formant_voice(180, 0.8, s, rough=1.0), 400) * 0.6, 1.1)
    return fade(y, 0.05, 0.2)

def bandage(s):
    d = 1.0
    return bp(noise(d, s), 1500, 6000) * (0.5 + 0.5 * np.sin(2 * np.pi * 9 * T(d))) * env(int(d * SR), 0.05, 0.4)

def drink(s):
    y = np.zeros(int(1.2 * SR))
    for k in range(4):
        g = osc(glide(250, 500, 0.1), 0.1) * env(int(0.1 * SR), 0.005, 0.04) + lp(noise(0.1, s + k), 900) * env(int(0.1 * SR), 0.002, 0.03)
        y = mixat(y, g, k * 0.25)
    return y

def repeater(s):
    y = add(clank(s) * 0.3, bp(noise(0.25, s), 300, 3000) * env(int(0.25 * SR), 0.001, 0.05), osc(glide(900, 2400, 0.3), 0.3) * env(int(0.3 * SR), 0.01, 0.1) * 0.3)
    return y

def tape_play(s):
    d = 1.2
    y = thump(200, 0.1, s=s) * 0.6
    y = pad(y, d)
    hiss = hp(noise(d + 0.1, s), 4000)[:len(y)] * 0.1 * np.minimum(1, T(d + 0.1)[:len(y)] * 4)
    return y + hiss

def page_turn(s):
    d = 0.5
    return bp(noise(d, s), 1500, 8000) * np.sin(np.linspace(0, np.pi, int(d * SR))) ** 3

def pulse(s):
    d = 1.5
    return reverb(osc(220, d) * env(int(d * SR), 0.3, 0.5) * (0.6 + 0.4 * osc(4, d)) + osc(330, d) * 0.3 * env(int(d * SR), 0.3, 0.5), 0.5, 2, s=s)

def portal_hum(s):
    d = 6.0
    y = sum(osc(f, d) * a for f, a in ((73.4, 0.5), (110, 0.3), (146.8 * 1.003, 0.2)))
    y *= 0.7 + 0.3 * np.sin(2 * np.pi * 0.5 * T(d))
    y += bp(noise(d, s), 1500, 3000) * 0.05
    return fade(y, 1, 1)

def portal_open(s):
    d = 4.0
    y = osc(glide(60, 400, d, curve=2), d, 'saw') * env(int(d * SR), 2.5, 0.8) * 0.4 + bp(noise(d, s), 200, 4000) * env(int(d * SR), 3.0, 0.6)
    y = mixat(y, slam(s) * 0.8, 3.0)
    return reverb(y, 0.4, 2.5, s=s)

def unseal(s):
    d = 3.0
    y = np.zeros(int(d * SR))
    for k in range(5):
        y = mixat(y, clank(s + k) * 0.5, k * 0.15)
    y = mixat(y, choir(s, 2.0, 220) * 0.6, 0.6)
    return y

def ignite(s):
    d = 0.8
    return bp(noise(d, s), 500, 5000) * env(int(d * SR), 0.01, 0.25) + lp(brown(d, s), 300) * env(int(d * SR), 0.05, 0.3) * 0.5

def bleed(s):
    d = 0.6
    y = lp(noise(d, s), 700) * env(int(d * SR), 0.01, 0.15)
    return add(y, osc(glide(300, 180, d), d) * env(int(d * SR), 0.01, 0.1) * 0.2)

def fracture(s):
    y = np.zeros(int(0.8 * SR))
    for k in range(3):
        y = mixat(y, hp(noise(0.03, s + k), 1500) * env(int(0.03 * SR), 0.0005, 0.01), k * 0.025)
    y = mixat(y, thump(120, 0.3, s=s) * 0.6, 0)
    return y

def sever(s):
    d = 2.0
    y = add(osc(glide(2400, 400, d), d) * env(int(d * SR), 0.005, 0.6) * 0.5, wail(s, 1.5, 700) * 0.6)
    return reverb(y, 0.5, 2, s=s)

def heal(s):
    d = 1.5
    y = sum(bell(523 * m, d, decay=3) for m in (1, 1.25, 1.5)) * 0.3
    return reverb(y, 0.4, 1.5, s=s)

# ------------------------------------------------------------------ music

def music_track(name, s, d, root, mode, drone=1.0, plucks=0.0, perc=0.0, choir_amt=0.0, box=0.0, bpm=70, dissonance=0.0):
    sr = MSR
    n = int(d * sr)
    L = np.zeros(n); R = np.zeros(n)
    r = rng(s)
    minor = [0, 2, 3, 5, 7, 8, 10]
    chords = [[0, 3, 7], [-4, 0, 3], [-7, -3, 0], [-2, 2, 5]] if mode == 'minor' else [[0, 3, 6], [1, 4, 7], [-1, 3, 6], [0, 4, 7]]
    seg = d / 4
    for ci in range(4):
        ch = chords[ci % len(chords)]
        tt = T(seg + 2, sr)
        for k, iv in enumerate(ch):
            f = root * 2 ** (iv / 12)
            for det, pan in ((-0.003, 0.2), (0.003, 0.8)):
                v = osc(f * (1 + det), seg + 2, 'saw', sr) * 0.5 + osc(f / 2, seg + 2, 'sin', sr)
                v = lp(v, 500 + 300 * k, sr) * drone * 0.18
                e = np.minimum(1, np.minimum(tt / 1.5, (seg + 2 - tt) / 1.5))
                v *= e
                at = int(ci * seg * sr)
                j = min(n, at + len(v))
                L[at:j] += v[:j - at] * (1 - pan); R[at:j] += v[:j - at] * pan
        if dissonance:
            v = osc(root * 2 ** (1 / 12) * 2, seg, 'sin', sr) * dissonance * 0.08 * np.sin(np.linspace(0, np.pi, int(seg * sr)))
            mixat(L, v, ci * seg, sr); mixat(R, v * 0.6, ci * seg, sr)
    if plucks:
        beat = 60 / bpm
        t = 0.0
        while t < d - 2:
            if r.random() < 0.55:
                deg = minor[r.integers(0, 7)] + 12 * r.integers(0, 2)
                f = root * 2 * 2 ** (deg / 12)
                p = pluck(f, 2.0, sr, s=int(t * 100)) * plucks * 0.35
                pan = r.random()
                mixat(L, p * (1 - pan), t, sr); mixat(R, p * pan, t, sr)
            t += beat * r.choice([0.5, 1, 1, 2])
    if box:
        mb = music_box(s, min(d, 16.0), sr) * box * 0.6
        for at in np.arange(2, d - 16, 24):
            mixat(L, mb, at, sr); mixat(R, mb * 0.8, at + 0.01, sr)
    if choir_amt:
        c = choir(s, min(d, 12.0), root, sr) * choir_amt * 0.4
        for at in np.arange(4, d - 12, 16):
            mixat(L, c, at, sr); mixat(R, c, at + 0.02, sr)
    if perc:
        beat = 60 / bpm
        pattern = [1, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 0, 1, 0, 0]
        i = 0; t = 0.0
        while t < d - 1:
            if pattern[i % 16]:
                h = thump(55 if i % 8 == 0 else 80, 0.5, sr, s=i) * perc * 0.5
                mixat(L, h, t, sr); mixat(R, h, t, sr)
            if i % 4 == 2:
                tk = bp(noise(0.08, i, sr), 2000, 8000, sr) * env(int(0.08 * sr), 0.001, 0.02, sr) * perc * 0.15
                mixat(L, tk * 0.7, t, sr); mixat(R, tk, t, sr)
            t += beat / 2; i += 1
    # Low bed so it never drops to digital silence.
    bed = lp(brown(d, s, sr), 120, sr) * 0.08
    L += bed; R += bed
    L = reverb(L, 0.35, 3.0, sr, s=s)[:n]; R = reverb(R, 0.35, 3.0, sr, s=s + 1)[:n]
    st = np.stack([fade(L, 3, 4, sr), fade(R, 3, 4, sr)], 1)
    return st / (np.max(np.abs(st)) + 1e-9) * 0.8

MUSIC = {
    'mansion': dict(s=1, d=72, root=110, mode='minor', box=1.0, plucks=0.4, bpm=60),
    'forest': dict(s=2, d=80, root=98, mode='minor', plucks=0.5, dissonance=0.5, bpm=54),
    'drowned': dict(s=3, d=80, root=87.3, mode='minor', choir_amt=0.6, drone=1.2, bpm=50),
    'cathedral': dict(s=4, d=80, root=73.4, mode='minor', choir_amt=1.0, drone=1.0, bpm=48),
    'crimson': dict(s=5, d=72, root=82.4, mode='dim', drone=1.3, perc=0.4, dissonance=1.0, bpm=64),
    'eye': dict(s=6, d=72, root=65.4, mode='dim', drone=1.4, choir_amt=0.5, perc=0.3, dissonance=1.0, bpm=60),
    'tension': dict(s=7, d=48, root=69.3, mode='dim', drone=1.2, dissonance=1.5, perc=0.2, bpm=80),
    'boss_widow': dict(s=8, d=64, root=110, mode='minor', box=0.7, perc=0.9, choir_amt=0.4, plucks=0.6, bpm=96),
    'boss_king': dict(s=9, d=64, root=73.4, mode='minor', perc=1.0, choir_amt=0.9, drone=1.2, bpm=84),
    'boss_storm': dict(s=10, d=64, root=82.4, mode='dim', perc=1.0, choir_amt=0.7, drone=1.3, dissonance=0.8, bpm=112),
    'ending': dict(s=11, d=80, root=130.8, mode='minor', plucks=0.6, box=0.5, choir_amt=0.4, bpm=56),
    'title': dict(s=12, d=64, root=110, mode='minor', box=1.0, drone=0.8, bpm=56),
}

# ------------------------------------------------------------------ table


# ---------------------------------------------------------------- interface, lives, mimics
def fit(x, n):
    return x[:n] if len(x) >= n else np.concatenate([x, np.zeros(n - len(x))])

def ui_glitch(s):
    d = 0.45
    r = rng(s); n = int(d * SR)
    gate = np.repeat(r.random(n // 220 + 1) > 0.45, 220)[:n]
    y = bp(noise(d, s), 900, 7000) * gate * 0.7 + osc(glide(1800, 300, d), d, 'saw') * gate * 0.15
    return fade(np.tanh(y * 2.5), 0.002, 0.05)

def ui_hover(s):
    d = 0.18
    y = bp(noise(d, s), 2000, 6000) * env(int(d * SR), 0.002, 0.15) * 0.5 + osc(glide(900, 600, d), d) * env(int(d * SR), 0.002, 0.12) * 0.2
    return y

def ui_click(s):
    d = 0.25
    return add(thump(90, d, s=s) * 0.6, bp(noise(d, s), 1500, 5000) * env(int(d * SR), 0.001, 0.05) * 0.5)

def paper_tear(s):
    d = 1.6
    r = rng(s); n = int(d * SR)
    crackle = (r.random(n) > 0.985) * r.standard_normal(n) * 1.5
    body = bp(noise(d, s), 700, 6500) * (0.35 + 0.65 * np.abs(np.sin(np.linspace(0, 9, n)))) * 0.5
    y = (bp(crackle, 1200, 8000) + body) * env(n, 0.03, 0.5, hold=0.9)
    low = thump(70, 0.8, s=s) * 0.35
    return reverb(add(y, low), 0.25, 1.2, s=s)

def paper_rustle(s):
    d = 0.7
    return bp(noise(d, s), 1500, 7000) * env(int(d * SR), 0.05, 0.4) * 0.6

def glass_crack(s):
    d = 0.9
    r = rng(s); n = int(d * SR)
    ticks = (r.random(n) > 0.996) * r.standard_normal(n) * 2.0
    y = hp(ticks, 2500) + bp(noise(d, s), 3000, 9000) * env(n, 0.001, 0.08) * 0.4
    return reverb(y, 0.3, 1.0, s=s)

def glass_shatter(s):
    d = 2.6
    r = rng(s); n = int(d * SR)
    shards = sum(bell(2000 + r.random() * 5000, d, decay=6 + r.random() * 6) * (0.2 + 0.3 * r.random()) for _ in range(14))
    burst = bp(noise(d, s), 1500, 9000) * env(n, 0.001, 0.6) * 0.8
    return reverb(add(burst, shards * 0.5, thump(50, 1.2, s=s) * 0.5), 0.45, 2.2, s=s)

def final_toll(s):
    d = 6.0
    y = add(bell(55, d, decay=0.6) * 0.8, bell(110.5, d, decay=0.9) * 0.4, bell(164, d, decay=1.4) * 0.25)
    y = add(y, lp(noise(d, s), 200) * env(int(d * SR), 1.0, 4.0) * 0.4)
    return reverb(y, 0.6, 3.5, s=s)

def life_lost(s):
    d = 3.0
    snuff = bp(noise(0.5, s), 300, 3000) * env(int(0.5 * SR), 0.01, 0.4) * 0.6
    boom = thump(38, 2.5, s=s)
    breath = lp(noise(d, s + 1), 900) * env(int(d * SR), 0.6, 2.0) * 0.25
    return reverb(add(snuff, boom * 0.8, breath), 0.5, 2.5, s=s)

def game_over(s):
    d = 7.0
    y = add(osc(glide(110, 55, d), d, 'saw') * 0.25, osc(glide(116, 52, d), d, 'saw') * 0.25)
    y = lp(y, 900) * env(int(d * SR), 0.3, 3.0, hold=0.4)
    y = add(y, choir(s, d, root=73.4) * 0.6, bell(65.4, d, decay=0.5) * 0.6)
    return reverb(y, 0.6, 3.0, s=s)

def mimic_reveal(s):
    d = 1.8
    v = formant_voice(210, d, s, rough=0.2)
    n = int(d * SR)
    bend = np.interp(np.arange(n), [0, n * 0.35, n], [1.0, 1.0, 0.0])
    y = fit(v, n) * bend + fit(np.tanh(creature_voice(s, 70, d, rough=3.0, low=120, growl=0.8) * 3), n) * (1 - bend) * 0.9
    return reverb(y, 0.4, 1.8, s=s)

def mimic_consume(s):
    d = 3.2
    y = add(wail(s, 1.6, 300) * 0.5, np.tanh(creature_voice(s, 45, 2.0, rough=4.0, low=90, growl=1.0) * 3) * 0.8)
    y = mixat(y, swing(s, 100, 4000, 1.0) * 0.6, 1.2)
    return reverb(y, 0.55, 2.8, s=s)

def mimic_step(s):
    d = 0.35
    return add(thump(110, d, s=s) * 0.5, bp(noise(d, s), 300, 2000) * env(int(d * SR), 0.002, 0.1) * 0.3)

def formant_whisper(pitch, d, s=0, sr=SR):
    """The same syllables as formant_voice(pitch, d, s) (same random draws), breathed instead of voiced."""
    r = rng(s)
    n = int(d * sr)
    r.normal(0, 0.0004, n)                       # keep the generator in step with formant_voice
    src = noise(d, s + 1, sr)
    vowels = [(700, 1200), (400, 2000), (300, 900), (550, 1700), (350, 2300)]
    seg = sr // 7
    out = np.zeros(n)
    for k in range(0, n, seg):
        f1, f2 = vowels[r.integers(0, len(vowels))]
        chunk = src[k:k + seg]
        if len(chunk) < 64: break
        y = bp(chunk, f1 * 0.7, f1 * 1.4, sr) + 0.8 * bp(chunk, f2 * 0.8, f2 * 1.3, sr)
        e = np.sin(np.linspace(0, np.pi, len(chunk))) ** 0.7
        if r.random() < 0.15: e *= 0.1
        out[k:k + len(chunk)] = y * e
    return out

# A Mimic's calls: six short babbled lines. Each comes as a clear (voiced) layer and a breathy layer with the
# same syllables; the client blends them by the imitated player's own opt-in "breathiness" and pitches them.
MIMIC_CALL_LEN = [0.8, 1.0, 1.2, 0.9, 0.7, 1.3]

def mimic_call(i, breath):
    d = MIMIC_CALL_LEN[i]
    y = formant_whisper(170, d, 7000 + i) if breath else formant_voice(170, d, 7000 + i, rough=0.03)
    return reverb(fade(y, 0.02, 0.15), 0.25, 1.2, s=7000 + i)

V = 3  # variants for frequently-heard sounds

SFX = {
    'ambient.wind': (lambda s: wind(s), 2), 'ambient.wind_gust': (wind_gust, V), 'ambient.mansion': (mansion, 1),
    'ambient.creak': (creak, 4), 'ambient.forest': (forest, 2), 'ambient.whisper': (whisper, 4), 'ambient.drip': (drip, V),
    'ambient.water': (water, 2), 'ambient.choir': (lambda s: choir(s), 2), 'ambient.rumble': (rumble, 2), 'ambient.storm': (storm_amb, 1),
    'ambient.thunder': (thunder, V), 'ambient.footsteps': (footsteps, V), 'ambient.heartbeat': (heartbeat, 1), 'ambient.clock': (clock, 1),
    'ambient.music_box': (lambda s: music_box(s), 1), 'ambient.hum': (hum, 1),
    'event.door_creak': (door_creak, 2), 'event.knock': (knock, 2), 'event.sting': (sting, V), 'event.silence_ring': (silence_ring, 1),
    'event.whisper_close': (whisper_close, V), 'event.distort': (distort, 2),
    'entity.watcher.breath': (lambda s: creature_voice(s, 60, 1.6, rough=4.0), V), 'entity.watcher.vanish': (lambda s: reverb(swing(s, 200, 6000, 0.6), 0.5, 1.5, s=s), 2),
    'entity.hollow.groan': (lambda s: creature_voice(s, 95, 1.8, rough=1.5, low=150), V), 'entity.hollow.hurt': (lambda s: creature_voice(s, 140, 0.5, rough=1.0), V),
    'entity.hollow.death': (lambda s: (lambda y: y * np.linspace(1, 0.1, len(y)))(creature_voice(s, 110, 1.6, rough=1.5, low=150)), 2),
    'entity.crawler.click': (click, V), 'entity.crawler.screech': (screech, 2), 'entity.shade.wail': (lambda s: wail(s), V),
    'entity.hound.growl': (lambda s: creature_voice(s, 55, 1.5, rough=2.0, low=120, growl=0.9), V), 'entity.hound.bark': (lambda s: creature_voice(s, 160, 0.35, rough=2.0, growl=0.5), V),
    'entity.squire.clank': (clank, V), 'entity.wraith.howl': (lambda s: wail(s, 2.0, 380), 2),
    'entity.creature.death': (death_fx, V),
    'entity.widow.laugh': (laugh, 2), 'entity.widow.scream': (lambda s: wail(s, 2.2, 900), 2), 'entity.widow.hurt': (lambda s: wail(s, 0.6, 700), V),
    'entity.king.roar': (lambda s: roar(s, 60, 2.8), 2), 'entity.king.slam': (slam, V), 'entity.king.bell': (big_bell, 1), 'entity.king.hurt': (lambda s: roar(s, 80, 0.7, 1.5), V),
    'entity.storm.roar': (lambda s: roar(s, 48, 3.0, 3.0), 2), 'entity.storm.crack': (lambda s: thunder(s)[:int(2.0 * SR)], V), 'entity.storm.hurt': (lambda s: roar(s, 70, 0.8, 2.5), V),
    'entity.boss.death': (boss_death, 1),
    'item.lantern.swing': (lambda s: add(swing(s, 300, 2000) * 0.6, clank(s)[:int(0.35 * SR)] * 0.15), V), 'item.compass.tick': (compass_tick, 2),
    'item.spirit_box.static': (static, V), 'item.bandage': (bandage, 2), 'item.drink': (drink, 1), 'item.blade.swing': (swing, V),
    'item.hammer.slam': (slam, 2), 'item.repeater.fire': (repeater, 2), 'item.tape.play': (tape_play, 1), 'item.page_turn': (page_turn, V),
    'item.relic.pulse': (pulse, 1), 'block.portal.hum': (portal_hum, 1), 'block.portal.open': (portal_open, 1), 'block.gate.unseal': (unseal, 1),
    'block.candle.ignite': (ignite, 2), 'block.floor.creak': (lambda s: creak(s + 50) * 0.8, 4),
    'injury.bleed': (bleed, V), 'injury.fracture': (fracture, 2), 'injury.sever': (sever, 1), 'injury.heal': (heal, 1),
    'voice.mara': (lambda s: formant_voice(230, 1.2, s), 4), 'voice.theo': (lambda s: formant_voice(125, 1.2, s), 4),
    'ui.glitch': (ui_glitch, V), 'ui.hover': (ui_hover, V), 'ui.click': (ui_click, 2), 'ui.paper_tear': (paper_tear, 2),
    'ui.paper_rustle': (paper_rustle, V), 'ui.glass_crack': (glass_crack, V), 'ui.glass_shatter': (glass_shatter, 1), 'ui.final_toll': (final_toll, 1),
    'life.lost': (life_lost, 1), 'life.game_over': (game_over, 1),
    'entity.mimic.voice': (lambda s: formant_voice(180, 1.1, s, rough=0.05), 6), 'entity.mimic.reveal': (mimic_reveal, 2),
    'entity.mimic.consume': (mimic_consume, 1), 'entity.mimic.step': (mimic_step, V),
    **{f'entity.mimic.call.{i}': ((lambda s, i=i: mimic_call(i, False)), 1) for i in range(6)},
    **{f'entity.mimic.breath.{i}': ((lambda s, i=i: mimic_call(i, True)), 1) for i in range(6)},
    'voice.iris': (lambda s: formant_voice(260, 1.2, s, rough=0.1), 4), 'voice.entity': (lambda s: np.tanh(creature_voice(s, 50, 1.6, rough=3.0, low=100, growl=0.6) * 2), 4),
}

STREAM_LONG = {'ambient.wind', 'ambient.mansion', 'ambient.forest', 'ambient.storm', 'ambient.water'}


def write_ogg(path, data, sr, q=3):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as tmp:
        wp = tmp.name
    pcm = (np.clip(data, -1, 1) * 32767).astype(np.int16)
    ch = 1 if pcm.ndim == 1 else pcm.shape[1]
    with wave.open(wp, 'wb') as w:
        w.setnchannels(ch); w.setsampwidth(2); w.setframerate(sr); w.writeframes(pcm.tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wp, '-c:a', 'libvorbis', '-q:a', str(q), path], check=True)
    os.remove(wp)


def main(only=None):
    sounds = {}
    for name, (fn, variants) in SFX.items():
        files = []
        for v in range(variants):
            rel = name.replace('.', '/') + (f'_{v}' if variants > 1 else '')
            if only is None or only in name:
                y = norm(fn(1000 + v * 17 + sum(map(ord, name))))
                write_ogg(os.path.join(ROOT, 'sounds', rel + '.ogg'), y, SR)
            entry = {'name': 'nightmarestorm:' + rel}
            if name in STREAM_LONG:
                entry['stream'] = True
            files.append(entry)
        sounds[name] = {'subtitle': 'subtitles.nightmarestorm.' + name, 'sounds': files}
    for name, cfg in MUSIC.items():
        rel = 'music/' + name
        if only is None or only == 'music' or only == name:
            print('music', name, flush=True)
            write_ogg(os.path.join(ROOT, 'sounds', rel + '.ogg'), music_track(name, **cfg), MSR, q=2)
        sounds['music.' + name] = {'sounds': [{'name': 'nightmarestorm:' + rel, 'stream': True}]}
    # Proximity voice plays a live stream supplied in code (VoiceSoundInstance.getStream); the file named here
    # only satisfies sound resolution and is never actually read.
    sounds['voice.proximity'] = {'sounds': [{'name': 'nightmarestorm:ui/click_0', 'stream': True}]}
    json.dump(sounds, open(os.path.join(ROOT, 'sounds.json'), 'w'), indent=1)
    print('sounds ok', len(sounds))


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
