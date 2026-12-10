#!/usr/bin/env python3
"""LUMINA - procedural sound design.

Every sound is synthesised from scratch (noise, oscillators, filters and a
synthetic convolution reverb), so all audio in the pack is original.
Output: mono 44.1 kHz Ogg Vorbis files (Minecraft only positions mono sounds).

usage: gen_sounds.py <assets/lumina/sounds output dir>
"""
import os, subprocess, sys, tempfile
import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 44100
rng = np.random.default_rng(20261208)
OUT = sys.argv[1]


# --------------------------------------------------------------------------- helpers
def t_axis(sec):
    return np.arange(int(sec * SR)) / SR

def white(sec):
    return rng.standard_normal(int(sec * SR))

def brown(sec):
    b = np.cumsum(white(sec))
    b = signal.lfilter([1, -1], [1, -0.995], b)  # remove drift
    return b / (np.abs(b).max() + 1e-9)

def pink(sec):
    w = white(sec)
    b = [0.049922035, -0.095993537, 0.050612699, -0.004408786]
    a = [1, -2.494956002, 2.017265875, -0.522189400]
    return signal.lfilter(b, a, w)

def bp(x, lo, hi, order=4):
    sos = signal.butter(order, [lo, hi], btype="band", fs=SR, output="sos")
    return signal.sosfilt(sos, x)

def lp(x, f, order=4):
    return signal.sosfilt(signal.butter(order, f, btype="low", fs=SR, output="sos"), x)

def hp(x, f, order=4):
    return signal.sosfilt(signal.butter(order, f, btype="high", fs=SR, output="sos"), x)

def fade(x, fin=0.03, fout=0.08):
    n_in, n_out = int(fin * SR), int(fout * SR)
    x = x.copy()
    if n_in: x[:n_in] *= np.linspace(0, 1, n_in) ** 2
    if n_out: x[-n_out:] *= np.linspace(1, 0, n_out) ** 2
    return x

def reverb(x, decay=1.8, mix=0.35, damp=5000, predelay=0.012):
    n = int(decay * 1.5 * SR)
    t = np.arange(n) / SR
    ir = rng.standard_normal(n) * np.exp(-6.9 * t / decay)
    ir = lp(ir, damp, 2)
    ir = np.concatenate([np.zeros(int(predelay * SR)), ir])
    ir /= np.sqrt(np.sum(ir ** 2))
    wet = signal.fftconvolve(x, ir)[: len(x) + len(ir) - 1]
    dry = np.concatenate([x, np.zeros(len(wet) - len(x))])
    return dry * (1 - mix) + wet * mix

def norm(x, peak=0.89):
    return x / (np.abs(x).max() + 1e-9) * peak

def place(dst, src, at):
    i = int(at * SR)
    j = min(len(dst), i + len(src))
    if i < len(dst):
        dst[i:j] += src[: j - i]

def save(rel, x, peak=0.89):
    path = os.path.join(OUT, rel + ".ogg")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    x = norm(x, peak).astype(np.float32)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        wav = f.name
    wavfile.write(wav, SR, x)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", wav, "-ac", "1",
                    "-c:a", "libvorbis", "-q:a", "5", path], check=True)
    os.unlink(wav)
    print("  ", rel, f"{len(x)/SR:.1f}s")


# --------------------------------------------------------------------------- sound recipes
def droplet(freq, dur=0.02):
    t = t_axis(dur)
    chirp = np.sin(2 * np.pi * (freq * t + freq * 0.6 * t * t / dur))
    return chirp * np.exp(-t * 240) + rng.standard_normal(len(t)) * np.exp(-t * 900) * 0.6

def rain(sec=2.6, muffled=False):
    bed = bp(pink(sec), 300, 9000) * 0.5
    bed += hp(white(sec), 6000) * 0.08
    bed *= 1 + 0.15 * np.sin(2 * np.pi * 0.7 * t_axis(sec) + rng.uniform(0, 6))
    drops = np.zeros(int(sec * SR))
    for _ in range(int(sec * 140)):
        place(drops, droplet(rng.uniform(1800, 6500)) * rng.uniform(0.05, 0.4) ** 1.5, rng.uniform(0, sec - 0.03))
    x = bed + drops * 1.4
    if muffled:  # rain on a roof: dull patter + soft thuds
        x = lp(x, 900)
        for _ in range(int(sec * 25)):
            t = t_axis(0.05)
            place(x, np.sin(2 * np.pi * rng.uniform(120, 260) * t) * np.exp(-t * 90) * rng.uniform(0.1, 0.4), rng.uniform(0, sec - 0.06))
    return fade(x, 0.25, 0.35)

def thunder(sec=7.5):
    x = np.zeros(int(sec * SR))
    # Initial crack: bright, fast, slightly stuttered.
    crack_t = rng.uniform(0.02, 0.25)
    for k in range(rng.integers(2, 5)):
        dur = rng.uniform(0.08, 0.25)
        c = hp(white(dur), 900) * np.exp(-t_axis(dur) * rng.uniform(12, 30))
        place(x, c * rng.uniform(0.5, 1.0), crack_t + k * rng.uniform(0.03, 0.12))
    # Rolling rumble: brown noise shaped by several overlapping swells.
    rumble = lp(brown(sec), 160) * 2.2 + lp(white(sec), 420) * 0.15
    env = np.zeros(len(rumble))
    t = t_axis(sec)
    for _ in range(7):
        c = rng.uniform(0.2, sec * 0.6)
        w = rng.uniform(0.4, 1.8)
        env += rng.uniform(0.3, 1.0) * np.exp(-((t - c) / w) ** 2)
    env += np.exp(-np.maximum(t - 0.3, 0) / 2.2) * (t > 0.15)
    x += rumble * env * 0.9
    x = reverb(x, decay=3.5, mix=0.45, damp=2500)[: len(x)]
    return fade(x, 0.005, 1.2)

def cave(sec, seed):
    r = np.random.default_rng(seed)
    t = t_axis(sec)
    x = np.zeros(len(t))
    kind = seed % 3
    if kind == 0:  # deep breathing drone
        base = r.uniform(42, 70)
        for ratio, amp in [(1, 1.0), (1.5, 0.35), (2.003, 0.25), (2.997, 0.1)]:
            x += amp * np.sin(2 * np.pi * base * ratio * t + 0.4 * np.sin(2 * np.pi * 0.11 * t))
        x *= 0.25 * (0.5 + 0.5 * np.sin(np.pi * t / sec)) ** 2
        x += lp(pink(sec), 300) * 0.15 * np.sin(np.pi * t / sec) ** 3
    elif kind == 1:  # distant wind moan through tunnels
        w = bp(pink(sec), 180, 900, 2)
        center = r.uniform(280, 520)
        res = bp(white(sec), center * 0.97, center * 1.03, 2) * 6
        x = (w * 0.5 + res) * np.sin(np.pi * t / sec) ** 2 * (0.6 + 0.4 * np.sin(2 * np.pi * r.uniform(0.15, 0.4) * t))
    else:  # far away rockfall + echoing drips
        for _ in range(r.integers(4, 9)):
            at = r.uniform(0.3, sec * 0.7)
            d = r.uniform(0.04, 0.2)
            place(x, lp(white(d), r.uniform(600, 1800)) * np.exp(-t_axis(d) * 30) * r.uniform(0.2, 0.7), at)
    # Echoing water drips over everything.
    for _ in range(r.integers(2, 5)):
        f = r.uniform(900, 2400)
        d = 0.06
        tt = t_axis(d)
        drip = np.sin(2 * np.pi * f * tt * (1 + 2.5 * tt)) * np.exp(-tt * 70)
        place(x, drip * r.uniform(0.15, 0.4), r.uniform(0.2, sec - 1.0))
    x = reverb(x, decay=r.uniform(3.0, 4.5), mix=0.55, damp=3000, predelay=0.05)[: len(t)]
    return fade(x, 0.8, 1.5)

def crackle(sec, density, roar):
    x = lp(pink(sec), 380) * roar
    x *= 1 + 0.3 * np.sin(2 * np.pi * 1.3 * t_axis(sec))
    for _ in range(int(sec * density)):
        d = rng.uniform(0.002, 0.012)
        tt = t_axis(d)
        pop = hp(white(d), rng.uniform(1200, 4000), 2) * np.exp(-tt * rng.uniform(300, 900))
        place(x, pop * rng.uniform(0.1, 1.0) ** 2, rng.uniform(0, sec - 0.02))
    # occasional resin pops
    for _ in range(int(sec * 1.5)):
        d = 0.03
        tt = t_axis(d)
        place(x, np.sin(2 * np.pi * rng.uniform(300, 700) * tt) * np.exp(-tt * 150) * 0.8, rng.uniform(0, sec - 0.04))
    return fade(reverb(x, 0.4, 0.15)[: int(sec * SR)], 0.1, 0.3)

def underwater(sec=12.0):
    x = lp(brown(sec), 260) * 1.2 + lp(pink(sec), 600) * 0.25
    x *= 1 + 0.2 * np.sin(2 * np.pi * 0.09 * t_axis(sec))
    for _ in range(int(sec * 3)):
        d = rng.uniform(0.03, 0.09)
        tt = t_axis(d)
        f0 = rng.uniform(350, 900)
        b = np.sin(2 * np.pi * f0 * tt * (1 + 6 * tt)) * np.exp(-tt * 45)
        place(x, lp(b, 1500) * rng.uniform(0.05, 0.25), rng.uniform(0, sec - 0.1))
    x = reverb(x, 1.2, 0.4, 1200)[: len(x)]
    # seamless loop: crossfade the tail into the head
    n = int(1.5 * SR)
    ramp = np.linspace(0, 1, n)
    head = x[:n].copy()
    x[:n] = head * ramp + x[-n:] * (1 - ramp)
    return x[:-n]

def babble(sec=3.0):
    x = bp(pink(sec), 200, 2500) * 0.3
    for _ in range(int(sec * 30)):
        d = rng.uniform(0.02, 0.06)
        tt = t_axis(d)
        f = rng.uniform(280, 1100)
        place(x, np.sin(2 * np.pi * f * tt * (1 + 3 * tt)) * np.sin(np.pi * tt / d) * rng.uniform(0.05, 0.3), rng.uniform(0, sec - 0.07))
    return fade(reverb(x, 0.6, 0.25)[: int(sec * SR)], 0.3, 0.4)

def bell(freq, dur, bright=1.0):
    t = t_axis(dur)
    partials = [(1.0, 1.0, 1.2), (2.0, 0.55, 1.8), (2.76, 0.4, 2.6), (5.4, 0.25 * bright, 4.0), (8.93, 0.12 * bright, 6.0)]
    x = sum(a * np.sin(2 * np.pi * freq * r * t) * np.exp(-t * d * 2.2) for r, a, d in partials)
    return x * (1 - np.exp(-t * 900))

def levelup():
    sec = 2.6
    x = np.zeros(int(sec * SR))
    notes = [523.25, 659.25, 783.99, 1046.5, 1318.5]
    for i, f in enumerate(notes):
        place(x, bell(f, 1.8) * (0.7 + 0.06 * i), i * 0.085)
    # shimmering sparkle tail
    for _ in range(40):
        place(x, bell(rng.uniform(2500, 5000), 0.3, 0.5) * rng.uniform(0.02, 0.08), rng.uniform(0.3, 1.6))
    return fade(reverb(x, 2.2, 0.4, 7000)[: len(x)], 0.0, 0.5)

def orb():
    x = bell(1760, 0.45, 0.6)
    place(x, bell(2637, 0.35, 0.3) * 0.4, 0.0)
    return fade(reverb(x, 0.8, 0.3, 8000)[: len(x)], 0.0, 0.1)

def click():
    d = 0.06
    tt = t_axis(d)
    x = np.sin(2 * np.pi * 1450 * tt) * np.exp(-tt * 160) * 0.6 + hp(white(d), 3000, 2) * np.exp(-tt * 600) * 0.5
    x += np.sin(2 * np.pi * 420 * tt) * np.exp(-tt * 120) * 0.4
    return fade(x, 0.0, 0.01)

def lava_pop():
    d = 0.35
    tt = t_axis(d)
    f = rng.uniform(90, 160)
    x = np.sin(2 * np.pi * f * tt * (1 + 4 * tt)) * np.exp(-tt * 18) + lp(white(d), 700) * np.exp(-tt * 25) * 0.4
    return fade(reverb(x, 0.5, 0.2)[: len(tt)], 0.002, 0.05)


if __name__ == "__main__":
    print("Synthesising sounds into", OUT)
    for i in range(1, 5):
        save(f"weather/rain{i}", rain(), 0.7)
        save(f"weather/rain_roof{i}", rain(muffled=True), 0.7)
    for i in range(1, 4):
        save(f"weather/thunder{i}", thunder())
    for i in range(1, 10):
        save(f"ambient/cave{i}", cave(rng.uniform(6.0, 9.0), 100 + i), 0.75)
    for i in range(1, 4):
        save(f"fire/fire{i}", crackle(2.0, 70, 0.6))
        save(f"fire/campfire{i}", crackle(2.5, 110, 0.35))
        save(f"water/babble{i}", babble(), 0.6)
        save(f"lava/pop{i}", lava_pop(), 0.8)
    save("ambient/underwater_loop", underwater(), 0.6)
    save("ui/levelup", levelup())
    save("ui/orb", orb(), 0.7)
    save("ui/click", click(), 0.7)
