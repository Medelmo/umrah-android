"""App-Icon in 3D. Aufruf: python icon3d.py <groesse> <samples>. Schreibt out/vorn.png (Kaaba) und out/hinten.png (Marmorboden mit Schatten)."""
import sys, os, math
H0 = os.path.dirname(os.path.abspath(__file__)); S, N = sys.argv[1], sys.argv[2]
sys.argv = ['x', 'mekka', 'tag', S, N]; sys.path.insert(0, os.path.join(H0, '..', 'worlds'))
from kit import *
import bpy
s = reset(int(S), int(S), int(N)); s.view_settings.view_transform = 'Standard'; s.view_settings.look = 'None'; s.view_settings.exposure = -.15
bg = s.world.node_tree.nodes['Background']; bg.inputs[0].default_value = (.42, .52, .85, 1); bg.inputs[1].default_value = .55
gold = mat('gold', (1, .53, .10), .38, 1, emit=.28); gold2 = mat('gold2', (.85, .36, .05), .38, 1, emit=.16)
cloth = mat('cloth', (.006, .006, .011), .55, bump=(6, .10)); marble = mat('marble', (.93, .88, .79), .22); edge = mat('edge', (.80, .66, .42), .3)
W = 10.; H = 10.6; h = W / 2; front = []
def F(o): front.append(o); return o
def both(u, z, w, hh, d, m, bv=.03):
    F(box((u, -h - d / 2, z), (w, d, hh), m, bv)); F(box((-h - d / 2, u, z), (d, w, hh), m, bv))
F(box((0, 0, .35), (W + 1.3, W + 1.3, .7), marble, .2)); F(box((0, 0, .7 + H / 2), (W, W, H), cloth, .16))
zb = .7 + H * .735
F(box((0, 0, zb), (W + .22, W + .22, 1.75), gold, .05))
for dz in (1.16, -1.16): F(box((0, 0, zb + dz), (W + .2, W + .2, .2), gold2, .03))
for i in range(6):   # Rauten statt nachgemachter Schrift
    t = (i + .5) / 6 * W - h
    F(box((t, -h - .14, zb), (.80, .1, .80), cloth, .02, (0, math.pi / 4, 0))); F(box((-h - .14, t, zb), (.1, .80, .80), cloth, .02, (math.pi / 4, 0, 0)))
    F(box((t, -h - .2, zb), (.34, .1, .34), gold, .02, (0, math.pi / 4, 0))); F(box((-h - .2, t, zb), (.1, .34, .34), gold, .02, (math.pi / 4, 0, 0)))
dx = -h + 3.5   # Tuer
F(box((dx, -h - .08, 4.1), (2.9, .16, 4.5), gold2, .06)); F(box((dx, -h - .16, 4.1), (2.3, .16, 3.9), gold, .05)); F(box((dx, -h - .25, 4.1), (.09, .06, 3.7), gold2, 0))
back = [cyl((0, 0, -.7), 11.6, 1.4, marble, .25, 160)]
for r in (8.9, 10.5): back.append(ring((0, 0, .01), r, .13, gold2, .02))
d = Vector((-1, -1, 0)).normalized(); d.rotate(__import__('mathutils').Euler((0, 0, math.radians(9))))
cam = camera(d * 90 + Vector((0, 0, 25)), (0, 0, 7.0), 78)
light((4, -40, 22), (0, 0, 6), 15000, 6, (1, .86, .66)); light((-40, 2, 12), (0, 0, 6), 5200, 12, (.60, .72, 1)); light((14, 24, 24), (0, 0, 9), 15000, 6, (1, .66, .28))
common.OUT = os.path.join(H0, 'out', '')
for o in front: o.visible_camera = False
render('hinten.png')
for o in front: o.visible_camera = True
for o in back: o.visible_camera = False
render('vorn.png')
