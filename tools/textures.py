"""Erzeugt die 16x16-Blocktexturen der Mod (Minecraft-Stil, industriell)."""
import math, random, sys, os
from PIL import Image

OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)

def hexc(h, a=255):
    h = h.lstrip('#'); return (int(h[0:2],16), int(h[2:4],16), int(h[4:6],16), a)

def shade(c, f):
    return tuple(max(0, min(255, int(v*f))) for v in c[:3]) + (c[3],)

def noisy(base, amount=0.06, seed=0):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16,16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x,y), shade(base, 1 + rnd.uniform(-amount, amount)))
    return img

def rect(img, x1, y1, x2, y2, c):
    for x in range(x1, x2+1):
        for y in range(y1, y2+1):
            img.putpixel((x,y), c)

def frame(img, c_light, c_dark):
    for i in range(16):
        img.putpixel((i,0), c_light); img.putpixel((0,i), c_light)
        img.putpixel((i,15), c_dark); img.putpixel((15,i), c_dark)

def rivets(img, c, positions):
    for (x,y) in positions:
        img.putpixel((x,y), c)

def save(img, name):
    img.save(os.path.join(OUT, name + '.png'))

STEEL = hexc('#7c8389'); DARK_STEEL = hexc('#585e64'); LIGHT_STEEL = hexc('#a7adb2')

# Reaktordruckbehälter-Hülle: Stahlplatten mit Schweißnaht und Nieten
img = noisy(DARK_STEEL, 0.05, 1)
frame(img, shade(DARK_STEEL, 1.25), shade(DARK_STEEL, 0.7))
rect(img, 1, 7, 14, 8, shade(DARK_STEEL, 0.8))
rect(img, 1, 7, 14, 7, shade(DARK_STEEL, 1.15))
rivets(img, shade(LIGHT_STEEL, 1.0), [(3,3),(12,3),(3,12),(12,12)])
save(img, 'reactor_vessel_casing')

# Brennelement: Gitter aus Brennstäben (Seite) und Draufsicht (Gitter)
img = noisy(hexc('#3a4148'), 0.04, 2)
for x in range(1, 16, 3):
    rect(img, x, 0, x+1, 15, hexc('#9aa39c'))
    rect(img, x, 0, x, 15, hexc('#c2cbc4'))
for y in (2, 8, 13):
    rect(img, 0, y, 15, y, hexc('#6d757c'))
save(img, 'fuel_assembly')
img = noisy(hexc('#2e353b'), 0.04, 3)
for x in range(1, 16, 3):
    for y in range(1, 16, 3):
        rect(img, x, y, x+1, y+1, hexc('#a9b3ab'))
        img.putpixel((x,y), hexc('#d3dcd5'))
save(img, 'fuel_assembly_top')

# Steuerstabantrieb: Antriebsrohre
img = noisy(STEEL, 0.05, 4)
for x in (2, 6, 10, 13):
    rect(img, x, 0, x+1, 15, shade(LIGHT_STEEL, 1.05))
    rect(img, x+1, 0, x+1, 15, shade(STEEL, 0.75))
rect(img, 0, 4, 15, 5, shade(DARK_STEEL, 0.9))
rect(img, 0, 11, 15, 12, shade(DARK_STEEL, 0.9))
save(img, 'control_rod_drive')
img = noisy(DARK_STEEL, 0.05, 5)
for x in range(2, 15, 4):
    for y in range(2, 15, 4):
        rect(img, x-1, y-1, x+1, y+1, LIGHT_STEEL); img.putpixel((x,y), hexc('#30353a'))
save(img, 'control_rod_drive_top')

# Controller-Front mit Statusanzeige
def controller(on):
    img = noisy(DARK_STEEL, 0.05, 6)
    frame(img, shade(DARK_STEEL, 1.25), shade(DARK_STEEL, 0.7))
    rect(img, 3, 3, 12, 8, hexc('#1b1f23'))
    rect(img, 3, 3, 12, 3, hexc('#3a4047'))
    col = hexc('#4caf50') if on else hexc('#e04040')
    rect(img, 4, 5, 6, 6, col)
    rect(img, 8, 5, 11, 5, hexc('#4a90c2')); rect(img, 8, 7, 10, 7, hexc('#b8bec6'))
    rect(img, 4, 11, 11, 12, hexc('#2a2f35'))
    rivets(img, LIGHT_STEEL, [(2,14),(13,14)])
    for x in (5, 7, 9):
        img.putpixel((x, 11), hexc('#f0a030') if not on else hexc('#4caf50'))
    return img
save(controller(False), 'reactor_controller_front')
save(controller(True), 'reactor_controller_front_on')

# Lackierte Maschinengehäuse
def housing(base, seed, fins=False, plate=False):
    img = noisy(base, 0.05, seed)
    frame(img, shade(base, 1.2), shade(base, 0.65))
    if fins:
        for y in range(3, 13, 2):
            rect(img, 2, y, 13, y, shade(base, 0.7))
    if plate:
        rect(img, 5, 5, 10, 8, hexc('#d9d9d0')); rect(img, 6, 6, 9, 6, hexc('#55595d')); rect(img, 6, 7, 8, 7, hexc('#55595d'))
    return img

RED = hexc('#9b3a32'); BLUE = hexc('#355f8c'); GREEN = hexc('#4f7a55'); TURB = hexc('#b7bcb3')
save(housing(RED, 7, fins=True), 'coolant_pump_side')
save(housing(RED, 8, plate=True), 'coolant_pump_front')
img = housing(shade(RED, 0.9), 9)
for r in range(2, 7):
    pass
rect(img, 4, 4, 11, 11, hexc('#3b3f44'))
for x in range(5, 11, 2): rect(img, x, 4, x, 11, hexc('#5c6166'))
save(img, 'coolant_pump_top')
save(housing(BLUE, 10, fins=True), 'cooling_water_pump_side')
save(housing(BLUE, 11, plate=True), 'cooling_water_pump_front')
save(housing(shade(BLUE, 0.9), 12), 'cooling_water_pump_top')

# Druckhalter und Dampferzeuger: helle Behälter
img = noisy(hexc('#cfd3d6'), 0.04, 13)
rect(img, 0, 5, 15, 5, hexc('#9aa0a5')); rect(img, 0, 11, 15, 11, hexc('#9aa0a5'))
for x in (0, 15): rect(img, x, 0, x, 15, hexc('#aeb3b7'))
save(img, 'pressurizer')
img = noisy(hexc('#c4c9cc'), 0.04, 14)
for x in (3, 8, 12): rect(img, x, 0, x, 15, hexc('#9fa5aa'))
rect(img, 0, 0, 15, 0, hexc('#e0e3e5')); rect(img, 0, 15, 15, 15, hexc('#8b9195'))
save(img, 'steam_generator')

# Turbine: hellgraues Gehäuse mit Welle in der Front
save(housing(TURB, 15, fins=False), 'turbine_side')
img = housing(TURB, 16)
rect(img, 5, 5, 10, 10, hexc('#7d837a')); rect(img, 6, 6, 9, 9, hexc('#5a5f58')); rect(img, 7, 7, 8, 8, hexc('#c9a227'))
save(img, 'turbine_front')
img = housing(shade(TURB, 0.95), 17)
for y in range(2, 15, 3): rect(img, 1, y, 14, y, shade(TURB, 0.8))
save(img, 'turbine_top')
save(housing(GREEN, 18, fins=True), 'generator_side')
img = housing(GREEN, 19)
rect(img, 4, 4, 11, 11, shade(GREEN, 0.7)); rect(img, 6, 6, 9, 9, hexc('#c9a227'))
rect(img, 2, 13, 5, 13, hexc('#e04040')); rect(img, 10, 13, 13, 13, hexc('#4caf50'))
save(img, 'generator_front')
save(housing(shade(GREEN, 0.9), 20), 'generator_top')

# Kondensator: Rohrbündel
img = noisy(hexc('#5f7584'), 0.05, 21)
frame(img, hexc('#7d93a2'), hexc('#43525c'))
for x in range(2, 15, 3):
    for y in range(2, 15, 3):
        img.putpixel((x,y), hexc('#2c363d')); img.putpixel((x+1,y), hexc('#8fa6b5'))
save(img, 'condenser')

# Rohre
img = noisy(STEEL, 0.03, 22)
for y in range(16):
    for x in range(16):
        f = [0.7,0.85,1.0,1.1,1.15,1.1,1.0,0.95,0.9,0.85,0.8,0.75,0.72,0.7,0.7,0.7][x]
        img.putpixel((x,y), shade(STEEL, f))
for y in (3, 11): rect(img, 0, y, 15, y, shade(STEEL, 0.6))
save(img, 'pipe')
img = noisy(DARK_STEEL, 0.03, 23)
rect(img, 3, 3, 12, 12, shade(STEEL, 1.1)); rect(img, 5, 5, 10, 10, hexc('#2a2e32'))
save(img, 'pipe_end')
WHITE = hexc('#e8e8e4')
img = Image.new('RGBA', (16,16))
for y in range(16):
    for x in range(16):
        f = [0.82,0.9,1.0,1.04,1.06,1.04,1.0,0.98,0.96,0.94,0.92,0.9,0.88,0.86,0.85,0.84][x]
        img.putpixel((x,y), shade(WHITE, f))
for y in (1, 8, 15): rect(img, 0, y, 15, y, hexc('#9da3a8'))
save(img, 'insulated_pipe')
img = noisy(WHITE, 0.03, 24)
rect(img, 3, 3, 12, 12, hexc('#9da3a8')); rect(img, 5, 5, 10, 10, hexc('#3a3f44'))
save(img, 'insulated_pipe_end')

# Monitor: schwarzer Bildschirm mit schmalem Rahmen; Gehäuse dunkelgrau
img = Image.new('RGBA', (16,16), hexc('#111417'))
for i in range(16):
    for p in ((i,0),(0,i),(i,15),(15,i)): img.putpixel(p, hexc('#2b3035'))
save(img, 'monitor_front')
img = noisy(hexc('#2b3035'), 0.05, 25)
for y in range(4, 13, 2): rect(img, 4, y, 11, y, hexc('#1d2125'))
save(img, 'monitor_side')

# Bedienpult
img = noisy(hexc('#3a4047'), 0.04, 26)
frame(img, hexc('#4a5159'), hexc('#262b30'))
for (x,y,c) in [(3,4,'#4caf50'),(6,4,'#4caf50'),(9,4,'#f0a030'),(12,4,'#4a90c2'),(3,8,'#b8bec6'),(6,8,'#b8bec6'),(9,8,'#b8bec6'),(12,8,'#e04040')]:
    rect(img, x-1, y-1, x, y, hexc(c))
rect(img, 2, 11, 13, 13, hexc('#1b1f23')); rect(img, 3, 12, 8, 12, hexc('#4a90c2'))
save(img, 'control_desk_top')
img = noisy(hexc('#8a9096'), 0.04, 27)
frame(img, hexc('#a2a8ad'), hexc('#5e646a'))
rect(img, 2, 2, 13, 3, hexc('#3a4047'))
save(img, 'control_desk_side')
img = noisy(hexc('#8a9096'), 0.04, 28)
frame(img, hexc('#a2a8ad'), hexc('#5e646a'))
rect(img, 2, 2, 13, 3, hexc('#3a4047')); rect(img, 6, 8, 9, 9, hexc('#5e646a'))
save(img, 'control_desk_front')

# Transformator: graugrüner Kessel mit Kühlrippen, Typenschild und verschraubtem Deckel
TRAFO = hexc('#6c776f')
img = housing(TRAFO, 29)
for x in range(2, 14, 2):
    rect(img, x, 2, x, 13, shade(TRAFO, 0.68)); rect(img, x+1, 2, x+1, 13, shade(TRAFO, 1.15))
save(img, 'transformer_side')
img = housing(TRAFO, 30, plate=True)
rect(img, 2, 12, 13, 12, shade(TRAFO, 0.7)); rivets(img, LIGHT_STEEL, [(2,2),(13,2),(2,14),(13,14)])
save(img, 'transformer_front')
img = housing(shade(TRAFO, 0.9), 31)
rect(img, 2, 2, 13, 13, shade(TRAFO, 0.8))
rivets(img, LIGHT_STEEL, [(3,3),(8,3),(12,3),(3,8),(12,8),(3,12),(8,12),(12,12)])
save(img, 'transformer_top')

# Leistungsschalter: hellgrauer Schaltschrank mit zwei Türen, Hebel und Anzeigen
CAB = hexc('#9aa0a4')
img = housing(CAB, 32)
rect(img, 7, 1, 7, 14, shade(CAB, 0.65)); rect(img, 8, 1, 8, 14, shade(CAB, 1.15))
rect(img, 3, 3, 4, 3, hexc('#4caf50')); rect(img, 11, 3, 12, 3, hexc('#b03a32'))
rect(img, 5, 7, 5, 9, hexc('#30353a')); rect(img, 10, 7, 10, 9, hexc('#30353a'))
rect(img, 3, 12, 12, 12, shade(CAB, 0.7))
save(img, 'switchgear_front')
img = housing(shade(CAB, 0.95), 33)
for y in range(10, 14, 2): rect(img, 4, y, 11, y, shade(CAB, 0.65))
save(img, 'switchgear_side')
img = housing(shade(CAB, 0.85), 34)
rect(img, 5, 5, 10, 10, hexc('#585e64')); rect(img, 6, 6, 9, 9, hexc('#3a4047'))
save(img, 'switchgear_top')

# Notstromdiesel: gedecktes Ockergelb mit Motorblock (Seite), Kühlergrill (Front) und Abgassammler (oben)
OCHRE = hexc('#a8893a'); ANTHRACITE = hexc('#383d42')
img = housing(OCHRE, 35)
rect(img, 1, 3, 14, 11, ANTHRACITE)
for x in (2, 6, 10):
    rect(img, x, 4, x+2, 8, STEEL); rect(img, x, 4, x+2, 4, LIGHT_STEEL); img.putpixel((x+1, 6), ANTHRACITE)
rect(img, 1, 10, 14, 10, DARK_STEEL)
save(img, 'diesel_generator_side')
img = housing(OCHRE, 36)
rect(img, 3, 3, 12, 12, ANTHRACITE)
for y in range(4, 12, 2): rect(img, 4, y, 11, y, DARK_STEEL)
save(img, 'diesel_generator_front')
img = housing(shade(OCHRE, 0.9), 37)
rect(img, 1, 6, 14, 9, ANTHRACITE); rect(img, 1, 7, 14, 7, STEEL)
for x in (3, 8, 12): rect(img, x, 3, x+1, 6, DARK_STEEL)
save(img, 'diesel_generator_top')

# Lagerbehälter: blaugrauer Stahlzylinder mit senkrechten Kühlrippen, Deckel mit Schraubenkranz
CASK = hexc('#566b7c')
img = noisy(CASK, 0.04, 38)
for x in range(0, 16, 3):
    rect(img, x, 0, x, 15, shade(CASK, 1.22)); rect(img, x+1 if x < 15 else x, 0, x+1 if x < 15 else x, 15, shade(CASK, 0.72))
rect(img, 0, 0, 15, 1, shade(CASK, 0.85)); rect(img, 0, 14, 15, 15, shade(CASK, 0.65))
save(img, 'storage_cask')
img = noisy(shade(CASK, 0.8), 0.04, 39)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if d <= 7.5: img.putpixel((x, y), shade(CASK, 1.1 if d > 6 else 0.95 if d > 3 else 1.05))
for a in range(0, 360, 45):
    img.putpixel((round(7.5 + 5 * math.cos(math.radians(a))), round(7.5 + 5 * math.sin(math.radians(a)))), LIGHT_STEEL)
rect(img, 7, 7, 8, 8, ANTHRACITE)
save(img, 'storage_cask_top')

# Isolator: braunes glasiertes Porzellan, Metallkappen
PORCELAIN = hexc('#7a4a33')
img = noisy(PORCELAIN, 0.04, 40)
for y in (3, 7, 11): rect(img, 0, y, 15, y, shade(PORCELAIN, 1.3))
for y in (5, 9, 13): rect(img, 0, y, 15, y, shade(PORCELAIN, 0.7))
rect(img, 7, 0, 7, 15, shade(PORCELAIN, 1.2))
save(img, 'insulator')
save(noisy(hexc('#4d5359'), 0.06, 41), 'insulator_metal')
print('ok')

# Dampfschwaden (Partikel): weiche, weiße Wolken in vier Varianten
PARTICLES = os.path.join(OUT, '..', 'particle')
os.makedirs(PARTICLES, exist_ok=True)
for variant in range(4):
    rng = random.Random(100 + variant)
    blobs = [(16 + rng.uniform(-6, 6), 16 + rng.uniform(-6, 6), rng.uniform(5, 9)) for _ in range(7)]
    steam = Image.new('RGBA', (32, 32))
    for y in range(32):
        for x in range(32):
            density = max(1 - math.hypot(x - bx, y - by) / br for bx, by, br in blobs)
            if density <= 0:
                continue
            # oben hell, unten leicht schattiert; Deckkraft in Stufen, passend zum Pixelstil
            tone = 255 - int(26 * y / 31) - rng.randrange(5)
            steam.putpixel((x, y), (tone, tone, min(255, tone + 3), min(4, 1 + int(density * 6)) * 60))
    steam.save(os.path.join(PARTICLES, f'steam_{variant}.png'))
