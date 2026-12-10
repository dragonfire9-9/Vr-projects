"""The Mimic's true form, as a 64x64 player-layout skin: a gaunt grey thing in a dead person's clothes."""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/nightmarestorm/textures/entity/mimic.png')
R = random.Random(7)
img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
px = img.load()

def skin():
    v = R.randint(-10, 10)
    return (170 + v, 176 + v, 182 + v, 255)

def cloth():
    v = R.randint(-6, 6)
    return (30 + v, 27 + v, 33 + v, 255)

def box(u, v, w, h, d, paint):
    """Paints every face of a cube laid out the vanilla way; paint(face, x, y, fw, fh) -> colour."""
    faces = {
        'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
        'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
    for name, (x0, y0, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                c = paint(name, x, y, fw, fh)
                if c: px[x0 + x, y0 + y] = c

def head(face, x, y, w, h):
    c = skin()
    if face == 'front':
        if y in (3, 4) and x in (1, 2, 5, 6):
            return (6, 4, 8, 255) if not (y == 4 and x in (2, 5)) else (120, 14, 14, 255)
        if y == 2 and x in (1, 2, 5, 6): return (120, 124, 130, 255)          # sunken brows
        if y == 6 and 0 <= x <= 7: return (20, 12, 16, 255)                  # a mouth too wide for the face
        if y == 7 and x in (1, 6): return (60, 40, 44, 255)
    if face == 'top' and R.random() < 0.3: return (40, 38, 44, 255)          # thin, wet hair
    if face in ('left', 'right', 'back') and y < 3 and R.random() < 0.5: return (40, 38, 44, 255)
    return c

def body(face, x, y, w, h):
    if face in ('front', 'back') and R.random() < 0.08: return skin()        # tears in the cloth
    if face == 'front' and x == w // 2 and y < 6: return (18, 16, 20, 255)
    return cloth()

def arm(face, x, y, w, h):
    if face == 'bottom': return (60, 62, 66, 255)
    if y >= h - 2: return (88, 90, 96, 255) if R.random() < 0.6 else (40, 40, 44, 255)  # long grey fingers
    if y < 4: return cloth()
    return skin()

def leg(face, x, y, w, h):
    if face == 'bottom' or y >= h - 2: return skin()                         # bare feet
    return cloth()

box(0, 0, 8, 8, 8, head)
box(16, 16, 8, 12, 4, body)
box(40, 16, 4, 12, 4, arm)
box(32, 48, 4, 12, 4, arm)
box(0, 16, 4, 12, 4, leg)
box(16, 48, 4, 12, 4, leg)
os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT)
print('mimic skin ok')
