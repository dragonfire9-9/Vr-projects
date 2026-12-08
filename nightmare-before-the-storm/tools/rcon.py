#!/usr/bin/env python3
"""Tiny RCON client for driving the dev server in tests: rcon.py "cmd1" "cmd2" ..."""
import socket, struct, sys, time

def packet(sock, rid, ptype, body):
    data = struct.pack("<ii", rid, ptype) + body.encode() + b"\x00\x00"
    sock.sendall(struct.pack("<i", len(data)) + data)

def read(sock):
    hdr = b""
    while len(hdr) < 4:
        hdr += sock.recv(4 - len(hdr))
    n = struct.unpack("<i", hdr)[0]
    buf = b""
    while len(buf) < n:
        buf += sock.recv(n - len(buf))
    rid, ptype = struct.unpack("<ii", buf[:8])
    return rid, buf[8:-2].decode(errors="replace")

def main():
    s = socket.create_connection(("127.0.0.1", 25575), timeout=600)
    packet(s, 1, 3, "nbts")
    rid, _ = read(s)
    if rid == -1:
        sys.exit("auth failed")
    for i, cmd in enumerate(sys.argv[1:]):
        if cmd.startswith("sleep "):
            time.sleep(float(cmd[6:])); continue
        packet(s, 10 + i, 2, cmd)
        _, body = read(s)
        print(f"> {cmd}\n{body}")

main()
