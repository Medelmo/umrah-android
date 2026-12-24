"""Bausteine der fuenf Welten. Aufruf: python scene.py <name> <tag|nacht> [breite] [samples]"""
import sys, os, math, random
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'guide3d'))
import common
from common import *
common.OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', '')
NIGHT = len(sys.argv) > 2 and sys.argv[2] == 'nacht'
WIDTH = int(sys.argv[3]) if len(sys.argv) > 3 else 1080
SAMPLES = int(sys.argv[4]) if len(sys.argv) > 4 else 96

def stage(h=1.0, sun=(35, -40), sun_e=4.2, sun_col=(1, .86, .68), sky=(.62, .76, 1), sky_e=.75, night_sky=(.16, .22, .50), night_e=.42):
    s = reset(WIDTH, int(WIDTH * h), SAMPLES)
    bg = s.world.node_tree.nodes['Background']
    bg.inputs[0].default_value = (*(night_sky if NIGHT else sky), 1); bg.inputs[1].default_value = night_e if NIGHT else sky_e
    l = bpy.data.lights.new('sun', 'SUN'); l.energy = .55 if NIGHT else sun_e; l.angle = .02; l.color = (.62, .74, 1) if NIGHT else sun_col
    o = bpy.data.objects.new('sun', l); el, az = map(math.radians, sun)
    o.rotation_euler = (math.pi / 2 - el, 0, az); bpy.context.collection.objects.link(o)
    s.view_settings.exposure = .35 if NIGHT else .1
    s.cycles.sample_clamp_indirect = 6
    return s

def glow(name, col, day, night): return mat(name, col, .4, emit=night if NIGHT else day)

def outline(kind, w, spring, n=24, k=1.18):
    """Punkte einer Oeffnung (x,z), unten offen gedacht: 'pointed', 'horseshoe', 'round'."""
    r = w / 2; pts = [(-r, 0), (-r, spring)]
    if kind == 'round':
        pts += [(-r * math.cos(math.pi * i / n), spring + r * math.sin(math.pi * i / n)) for i in range(1, n)]
    elif kind == 'pointed':
        R = r * k * 1.25; cx = R - r; top = math.acos(cx / R)
        left = [(cx - R * math.cos(top * i / n), spring + R * math.sin(top * i / n)) for i in range(1, n + 1)]
        pts += left + [(-x, z) for x, z in reversed(left[:-1])]
    else:  # Hufeisen: Kreis groesser als die Oeffnung, unten eingezogen
        R = r * 1.16; a0 = -math.acos(r / R); cz = spring + R * math.sin(-a0)
        pts += [(-R * math.cos(a0 + (math.pi - 2 * a0) * i / (2 * n)), cz + R * math.sin(a0 + (math.pi - 2 * a0) * i / (2 * n))) for i in range(1, 2 * n)]
    return pts + [(r, spring), (r, 0)]

def plate(polys, depth, m, loc=(0, 0, 0), rot=0, bevel=.0):
    """Senkrechte Platte aus Umrissen in (x,z). Umrisse innerhalb anderer werden Loecher."""
    c = bpy.data.curves.new('plate', 'CURVE'); c.dimensions = '2D'; c.fill_mode = 'BOTH'; c.extrude = depth / 2; c.bevel_depth = bevel
    for pts in polys:
        s = c.splines.new('POLY'); s.points.add(len(pts) - 1); s.use_cyclic_u = True
        for p, (x, z) in zip(s.points, pts): p.co = (x, z, 0, 1)
    o = bpy.data.objects.new('plate', c); o.location = loc; o.rotation_euler = (math.pi / 2, 0, rot); c.materials.append(m)
    bpy.context.collection.objects.link(o); return o

def lathe(profile, m, loc=(0, 0, 0), seg=48, smooth=True, arc=None):
    """Drehkoerper aus (radius, hoehe)."""
    v = []; f = []; A = [math.radians(arc[0] + (arc[1] - arc[0]) * i / (seg - 1)) if arc else 2 * math.pi * i / seg for i in range(seg)]
    for r, z in profile: v += [(r * math.cos(a), r * math.sin(a), z) for a in A]
    for j in range(len(profile) - 1):
        for i in range(seg - 1 if arc else seg): a = j * seg + i; b = j * seg + (i + 1) % seg; f.append((a, b, b + seg, a + seg))
    o = mesh('lathe', v, f, m); o.location = loc
    if smooth:
        for p in o.data.polygons: p.use_smooth = True
    return o

def dome(r, stretch=1.0, onion=.0, n=28):
    return [(max(.001, r * math.cos(t) * (1 + onion * math.sin(2 * t))), r * stretch * math.sin(t) + (r * .16 * (t / (math.pi / 2)) ** 6)) for t in [math.pi / 2 * i / n for i in range(n + 1)]]

def crescent(x, y, z, s, m):
    cyl((x, y, z + s * .7), s * .05, s * 1.4, m, 0, 12)
    for i, k in enumerate((.22, .16, .11)): sphere((x, y, z + s * (.25 + i * .34)), s * k, m)
    pts = [(math.cos(a) * s * .42, math.sin(a) * s * .42) for a in [math.radians(118 + (304 * i / 30)) for i in range(31)]]
    inn = [(math.cos(a) * s * .33, math.sin(a) * s * .33 + s * .07) for a in [math.radians(118 + (304 * i / 30)) for i in range(31)]]
    plate([pts + inn[::-1]], s * .06, m, (x, y, z + s * 1.75))

def copies(o, places):
    """Verknuepfte Kopien: (x, y, z, drehung, groesse)."""
    for x, y, z, r, s in places:
        c = o.copy(); c.location = (x, y, z); c.rotation_euler = (o.rotation_euler.x, o.rotation_euler.y, r); c.scale = [s] * 3; bpy.context.collection.objects.link(c)

def pilgrims(places, white, dark, skin):
    """Kleine abstrakte Figuren ohne Gesicht, nur fuer Massstab und Leben."""
    def one(m):
        a = lathe([(.02, 0), (.30, .02), (.27, .7), (.25, 1.15), (.17, 1.42), (.02, 1.5)], m, (0, 0, -50), 12); b = sphere((0, 0, 0), .13, skin if m is white else dark); return a, b
    pro = [one(white), one(dark)]
    for i, (x, y, z) in enumerate(places):
        a, b = pro[0 if i % 5 < 3 else 1]
        for o, dz in ((a, 0), (b, 1.6)):
            c = o.copy(); c.location = (x, y, z + dz); bpy.context.collection.objects.link(c)
    for a, b in pro: b.location.z = -50
