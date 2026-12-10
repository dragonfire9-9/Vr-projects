#!/usr/bin/env python3
"""Resolve OptiFine-style #includes and compile every program with glslangValidator."""
import re, subprocess, sys, pathlib, tempfile
root = pathlib.Path(sys.argv[1])
inc = re.compile(r'^\s*#include\s+"([^"]+)"', re.M)
def expand(text, seen=()):
    def rep(m):
        p = m.group(1).lstrip('/')
        return expand((root / p).read_text(), seen + (p,))
    return inc.sub(rep, text)
fails = 0
tmp = pathlib.Path(tempfile.mkdtemp())
for f in sorted(root.glob('*.[vf]sh')):
    src = expand(f.read_text())
    ext = '.vert' if f.suffix == '.vsh' else '.frag'
    out = tmp / (f.stem + ext)
    out.write_text(src)
    r = subprocess.run(['glslangValidator', str(out)], capture_output=True, text=True)
    ok = r.returncode == 0
    fails += not ok
    print(('OK   ' if ok else 'FAIL ') + f.name)
    if not ok: print(r.stdout[-3000:])
sys.exit(1 if fails else 0)
