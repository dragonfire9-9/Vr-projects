#!/usr/bin/env python3
"""Automated visual check: drives a running dev server over RCON and screenshots the headless client
(Xvfb display :99). Usage: client_tour.py OUTDIR step [step...]; a step is 'name|cmd1;cmd2|wait_seconds'."""
import os, subprocess, sys, time
sys.path.insert(0, os.path.dirname(__file__))
import socket, struct

def rcon(cmds):
    s = socket.create_connection(("127.0.0.1", 25575), timeout=60)
    def pk(rid, t, body):
        d = struct.pack("<ii", rid, t) + body.encode() + b"\0\0"
        s.sendall(struct.pack("<i", len(d)) + d)
    def rd():
        n = struct.unpack("<i", s.recv(4))[0]
        b = b""
        while len(b) < n: b += s.recv(n - len(b))
        return b[8:-2].decode(errors="replace")
    pk(1, 3, "nbts"); rd()
    out = []
    for i, c in enumerate(cmds):
        pk(10 + i, 2, c); out.append(rd())
    s.close()
    return out

def shot(path):
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "x11grab", "-video_size", "1280x720", "-i", ":99", "-frames:v", "1", path],
                   env=dict(os.environ, DISPLAY=":99"), check=True)

if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for step in sys.argv[2:]:
        name, cmds, wait = step.split("|")
        for r in rcon([c for c in cmds.split(";") if c]):
            if r.strip(): print(name, ">", r.strip()[:200])
        time.sleep(float(wait))
        shot(os.path.join(out, name + ".png"))
        print("shot", name, flush=True)
