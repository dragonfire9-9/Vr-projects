#!/usr/bin/env python3
"""Original score for the VR Projects trailer. Everything is synthesized here,
except the thunder/rain one-shots, which come from the user's own Lumina mod
(procedurally generated originals)."""
import numpy as np, subprocess, sys
from scipy.signal import butter, sosfilt, fftconvolve

SR = 48000
DUR = 42.0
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



def whoosh(t0, dur=0.5, gain=0.25, up=True):
    n=int(dur*SR); t=np.arange(n)/SR; x=rng.standard_normal(n); k=t/dur
    out=np.zeros(n); seg=1024
    for i in range(0,n,seg):
        kk=k[i]; f=(400+6000*kk) if up else (6400-6000*kk)
        out[i:i+seg]=bp(x[max(0,i-2048):i+seg],max(80,f*0.6),min(f*1.4,20000))[-len(x[i:i+seg]):]
    e=np.sin(np.pi*k)**2; add(out*e,t0,gain,0,0.3)
def braam(t0, roots, dur=2.2, gain=0.22):
    n=int(dur*SR); t=np.arange(n)/SR; s=np.zeros(n)
    for r in roots:
        for d in (-0.01,0,0.008): s+=saw(note(r),dur,d)[:n]
    cut=200+2500*np.exp(-t*1.5)
    # time-varying lowpass approx: crossfade two filters
    a=lp(s,2600); b=lp(s,250); w=np.exp(-t*1.4); s=a*w+b*(1-w)
    s*=np.minimum(1,t/0.02)*np.exp(-t*0.9); add(s/len(roots),t0,gain,0,0.5)
def zap(t0,gain=0.15):
    n=int(0.9*SR); t=np.arange(n)/SR; f=80*2**(t*7); s=np.sin(2*np.pi*np.cumsum(f)/SR+3*np.sin(2*np.pi*np.cumsum(f*2.01)/SR))*np.exp(-t*3)
    add(s,t0,gain,0,0.4)
def glitter(t0,dur,gain=0.05,seed=1):
    r=np.random.default_rng(seed); k=0.0
    pool=[m('D6'),m('F6'),m('A6'),m('C7'),m('E6'),m('A5')]
    while k<dur:
        bell(pool[r.integers(len(pool))],t0+k,gain*(0.5+r.random()),r.random()*1.6-0.8,0.8); k+=0.06+r.random()*0.12
def tom(t0,gain=0.35,f0=110):
    n=int(0.6*SR); t=np.arange(n)/SR; f=f0*(0.6+0.4*np.exp(-t*20)); s=np.sin(2*np.pi*np.cumsum(f)/SR)*np.exp(-t*7); add(s,t0,gain,0,0.3)
def heartbeat(t0,gain=0.5):
    kick(t0,gain*0.7); kick(t0+0.22,gain*0.45)

# 0-4 dark intro
pad([m('D2'),m('A2')],0.0,4.2,gain=0.16,cutoff=420,att=2.5,rel=.6,rv=.5)
for tt in (0.9,1.9,2.9): heartbeat(tt,0.55)
riser(2.3,1.7,0.16); glitter(1.0,2.5,0.02,3)
# 4 power on
boom(4.0,1.0,3.5); zap(4.0,0.16); braam(4.0,[m('D1'),m('A1'),m('D2')],3.0,0.2)
pad([m('D3'),m('E3'),m('A3'),m('F4')],4.0,4.0,gain=0.10,cutoff=2200,att=0.4,rel=.6,rv=.8)
for k in range(8): bell(m(['D5','A5','E5','F5'][k%4]),4.0+k*0.5,0.035,(-.4,.4)[k%2])
# 8-11 build
pad([m('Bb2'),m('D3'),m('F3'),m('A3')],8.0,2.85,gain=0.10,cutoff=1600,att=.5,rel=.15,rv=.6)
for k in range(int(2.85/0.25)): pluck(m('D2')+(12 if k%2 else 0),8.0+k*0.25,0.08,0.12,0,900,0.15)
for k in range(int(2.85/0.125)): hat(8.0+k*0.125,0.03+0.04*k/22,0.3*(-1)**k)
riser(8.6,2.25,0.26)
for tt in (8.0,9.0,9.5,10.0,10.25,10.5): kick(tt,0.5)
for k in range(8): bass(m('D2')+12,4.0+k*0.5,0.45,0.14)
for k,tt in enumerate(np.cumsum([0.25,0.2,0.16,0.13,0.11,0.09,0.08,0.07])+9.6):
    if tt<10.85: tom(tt,0.25+0.03*k,90+k*12)
whoosh(10.55,0.45,0.3,True)
# 11 DROP (hover close-up)
boom(11.0,1.0,3.0); braam(11.0,[m('D1'),m('A1'),m('D2'),m('F2')],1.8,0.26); braam(12.8,[m('Bb0'),m('F1'),m('Bb1'),m('D2')],1.8,0.24)
glitter(11.0,3.5,0.045,7)
for b in range(22,29):
    tt=b*0.5; kick(tt,0.6); hat(tt+0.25,0.06)
    if b%2==1: snare(tt,0.25,0.4)
for k in range(14): bass(m('D2') if k<7 else m('Bb1'),11.0+k*0.25,0.24,0.24)
pad([m('D3'),m('F3'),m('A3'),m('D4')],11.0,1.8,gain=0.12,cutoff=3200,att=.02,rel=.3,rv=.6)
pad([m('Bb2'),m('D3'),m('F3'),m('Bb3')],12.8,1.7,gain=0.12,cutoff=3200,att=.02,rel=.3,rv=.6)
whoosh(14.35,0.45,0.32,True)
# 14.8 title slam
boom(14.8,1.1,3.0); braam(14.8,[m('D1'),m('A1'),m('D2'),m('A2')],2.2,0.28); taiko(14.8,0.6)
for k in range(6): bell(m(['D6','A5','F5','D5','A4','D5'][k]),14.9+k*0.3,0.05,(-.3,.3)[k%2])
pad([m('D3'),m('A3'),m('E4'),m('F4')],14.8,2.2,gain=.10,cutoff=2600,att=.05,rel=.4,rv=.9)
# 17-33 groove
prog=[(17,['D3','F3','A3','C4'],'D2'),(19,['Bb2','D3','F3','A3'],'Bb1'),(21,['F3','A3','C4','E4'],'F1'),(23,['C3','E3','G3','D4'],'C2'),
      (25,['D3','F3','A3','C4'],'D2'),(27,['Bb2','D3','F3','A3'],'Bb1'),(29,['G2','Bb2','D3','F3'],'G1'),(31,['A2','C#3','E3','A3'],'A1')]
for t0,ch,root in prog:
    pad([m(c) for c in ch],t0,2,gain=0.08,cutoff=2600,att=.1,rel=.4,rv=.5)
    arp=[m(c)+12 for c in ch]
    for k in range(16): pluck(arp[[0,1,2,3,2,1,0,2][k%8]],t0+k*0.125,0.04,0.16,(-.4,.4)[k%2],5200,0.3)
    for k in range(8): bass(m(root)+12,t0+k*0.25,0.22,0.2)
for b in range(34,66):
    tt=b*0.5
    if 29.5<=tt<31: continue
    kick(tt,0.52); hat(tt+0.25,0.06)
    if b%2==1: snare(tt,0.22)
for tt in (17.75,20.85,24.85,28.85): whoosh(tt,0.4,0.25,True)
boom(18.0,0.7,2.0); zap(18.0,0.1); glitter(18.0,1.2,0.04,9)
for tt in (23.6,27.0): tom(tt,0.3,140); bell(m('A6'),tt,0.05)
riser(29.4,1.6,0.2)
boom(31.0,0.8,2.0); braam(31.0,[m('A1'),m('E2'),m('A2')],1.8,0.2); glitter(31.0,1.5,0.04,11)
# 33-37 montage: hit on every cut
for i in range(8):
    tt=33+i*0.5; kick(tt,0.65); snare(tt,0.2,0.2); whoosh(tt-0.18,0.2,0.15,i%2==0)
    pluck(m(['D4','F4','A4','C5','D5','F5','A5','D6'][i]),tt,0.07,0.3,0,6000,0.4)
    bass(m(['D2','D2','Bb1','Bb1','C2','C2','A1','A1'][i])+12,tt,0.45,0.24)
for k in range(16): snare(36.0+k*0.0625,0.05+0.012*k,0.2)
riser(35.5,1.5,0.18)
# 37 finale
boom(37.0,1.1,4.5); braam(37.0,[m('D1'),m('A1'),m('D2'),m('F#2')],3.5,0.26); taiko(37.0,0.6)
pad([m('D3'),m('F#3'),m('A3'),m('D4'),m('A4')],37.0,3.6,gain=0.13,cutoff=2600,att=.05,rel=1.2,rv=1.0)
for k,nn in enumerate(['D6','A5','F#5','D5','A5','D6']): bell(m(nn),37.3+k*0.45,0.05,(-.3,.3)[k%2])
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
