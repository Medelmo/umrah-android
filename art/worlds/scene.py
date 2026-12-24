from kit import *
import kaaba as K

def minaret(P, x, y, H, r):
    s, g, w = P['stone'], P['gold'], P['lit']
    lathe([(r * 1.5, 0), (r * 1.5, H * .10), (r * 1.62, H * .105), (r * 1.62, H * .115), (r * 1.15, H * .12), (r * 1.08, H * .42)], s, (x, y, 0), 8, False)
    for z, k in ((.42, 1.0), (.66, .82)):
        lathe([(r * 1.05 * k, H * z), (r * 1.7 * k, H * (z + .035)), (r * 1.75 * k, H * (z + .037)), (r * 1.75 * k, H * (z + .06)), (r * 1.6 * k, H * (z + .06)), (r * 1.6 * k, H * (z + .04))], s, (x, y, 0), 8, False)
        for i in range(16):
            a = math.pi * 2 * (i + .5) / 16; cyl((x + r * 1.0 * k * math.cos(a), y + r * 1.0 * k * math.sin(a), H * (z + .095)), r * .07, H * .07, s, 0, 8)
        lathe([(r * .72 * k, H * (z + .04)), (r * .72 * k, H * (z + .13))], w, (x, y, 0), 16)
        lathe([(r * 1.25 * k, H * (z + .128)), (r * 1.25 * k, H * (z + .14)), (r * .9 * k, H * (z + .15)), (r * .84 * k, H * (z + .24))], s, (x, y, 0), 8 if z < .5 else 24, z > .5)
    lathe([(p, H * .90 + q) for p, q in dome(r * .74, 1.25, .12)], s, (x, y, 0)); crescent(x, y, H * .90 + r * 1.0, r * 1.7, g)

def mekka():
    stage(1.0, sun=(24, -58), sun_e=4.6, sun_col=(1, .80, .58))
    P = K.palette(); P['stone'] = mat('st', (.80, .74, .66), .55); P['lit'] = glow('lit', (1, .60, .24), .25, 5); P['lamp'] = glow('lamp', (1, .62, .26), .15, 1.5)
    P['kiswa'] = mat('kiswa2', (.009, .009, .012), .62, bump=(9, .10))
    K.kaaba(P); K.maqam(P)
    cyl((0, 0, -.6), 70, 1.2, P['marble'], .1, 192)
    for r in (12.5, 16, 19.5, 23, 26.5, 30, 34, 38, 42): ring((0, 0, .02), r, .07, P['line'], .012)
    # Arkaden in drei Geschossen, weiter Bogen hinter der Kaaba
    n = 30; R = 50
    for lvl, (z, h) in enumerate(((0, 9.5), (9.5, 7.4), (16.9, 6.0))):
        rr = R + lvl * 2.2; w = 2 * rr * math.sin(math.radians(150) / n / 2)
        proto = None
        for i in range(n):
            a = math.radians(-4 + 188 * (i + .5) / n); x, y = rr * math.cos(a), rr * math.sin(a); rot = a - math.pi / 2
            frame = [(-w / 2 * 1.26, 0), (w / 2 * 1.26, 0), (w / 2 * 1.26, h), (-w / 2 * 1.26, h)]
            if proto is None: proto = plate([frame, outline('pointed', w * .92, h * .42)], .9, P['stone'], (x, y, z), rot, .04)
            else: c = proto.copy(); c.location = (x, y, z); c.rotation_euler.z = rot; bpy.context.collection.objects.link(c)
        lathe([(rr + 5.5, z + .1), (rr + 5.5, z + h - .1)], P['lamp'], (0, 0, 0), 96, True, (-6, 186))
        lathe([(rr - .9, z + h - .35), (rr - .9, z + h + .1), (rr + 6, z + h + .1)], P['marble'], (0, 0, 0), 128, False, (-6, 186))
    for i in range(110):
        a = math.radians(-4 + 188 * i / 110); box((54 * math.cos(a), 54 * math.sin(a), 23.7), (.5, .8, 1.1), P['stone'], 0, (0, 0, a))
    for a, H in ((62, 60), (38, 63)): minaret(P, 60 * math.cos(math.radians(a)), 60 * math.sin(math.radians(a)), H, 2.5)
    random.seed(4); pts = []
    while len(pts) < 620:
        r = 11.5 + 26 * random.random() ** 1.5; a = random.random() * 2 * math.pi; x, y = r * math.cos(a), r * math.sin(a)
        if (abs(x) < 7.4 and abs(y) < 6.8) or (x > 5 and abs(y) < 6.8 and x < 16) or math.hypot(x + 1.2, y + 15.2) < 2.2: continue
        pts.append((x, y, 0))
    white, dark, skin = mat('w', (.92, .90, .86), .8), mat('d', (.03, .03, .035), .8), mat('sk', (.45, .29, .2), .7)
    pilgrims(pts, white, dark, skin)
    if NIGHT:
        for a in (20, 70, 110, 160, 215, 262, 310): light((44 * math.cos(math.radians(a)), 44 * math.sin(math.radians(a)), 27), (0, 0, 4), 4200, 5, (1, .80, .56))
    camera((-34, -63, 15.5), (-.5, 0, 16.0), 45)

def medina():
    stage(1.0, sun=(26, 48), sun_e=4.2, sun_col=(1, .78, .60), sky=(.70, .74, 1))
    st = mat('st', (.83, .76, .68), .55); red = mat('band', (.55, .30, .22), .6); gold = mat('gold', (.83, .58, .20), .28, 1)
    green = mat('dome', (.012, .20, .095), .34, bump=(2, .05)); lead = mat('lead', (.52, .56, .60), .4); lamp = glow('lamp', (1, .60, .26), .2, 1.6); lit = glow('lit', (1, .66, .30), .25, 9)
    marble = mat('marble', (.88, .86, .83), .16, noise=(.12, (.76, .73, .70))); P = dict(stone=st, gold=gold, lit=lit)
    cyl((0, 20, -.6), 130, 1.2, marble, .1, 128)
    # Gebetshalle mit Rundboegen, wechselnd hell und roetlich gebaendert
    w, h = 6.2, 11.5
    for i in range(-9, 10):
        x = i * w; plate([[(-w / 2, 0), (w / 2, 0), (w / 2, h), (-w / 2, h)], outline('round', w * .72, h * .48)], 1.2, st, (x, 24, 0), 0, .05)
        for k in range(9):
            a = math.pi * (k + .5) / 9; r = w * .36 + .42
            box((x + r * math.cos(a), 23.35, h * .48 + r * math.sin(a)), (.95, .25, .62), red if k % 2 else marble, .03, (0, -a, 0))
        for s in (-1, 1): cyl((x + s * w * .43, 23.2, h * .24), .34, h * .48, marble, .02, 24); box((x + s * w * .43, 23.2, h * .485), (.95, .95, .45), gold, .06)
        box((x, 24, h + 1.15), (.62, .8, 1.3), st, .1)
    box((0, 30, h * .5), (w * 19, .4, h), lamp, 0); box((0, 27, h + .25), (w * 19 + 1, 8, .6), st, .06); box((0, 40, h * .5), (w * 19, 18, h), st, .1)
    # die gruene Kuppel ueber dem Tambour, daneben die flacheren
    def kuppel(x, y, z, r, m, s=1.0, o=.10):
        lathe([(r * 1.05, z), (r * 1.05, z + r * .62), (r * 1.13, z + r * .66), (r * 1.13, z + r * .74), (r * .98, z + r * .76)], st, (x, y, 0), 16, False)
        for i in range(16):
            a = 2 * math.pi * (i + .5) / 16; plate([outline('round', r * .20, r * .22, 8)], .3, lit, (x + r * 1.03 * math.cos(a), y + r * 1.03 * math.sin(a), z + r * .14), a + math.pi / 2)
        lathe([(p, z + r * .76 + q) for p, q in dome(r, 1.06 * s, o)], m, (x, y, 0), 96); crescent(x, y, z + r * (.76 + 1.18 * s), r * .62, gold)
    kuppel(4.5, 38, h, 7.4, green)
    for x, r in ((-15, 4.0), (-26, 3.4), (22, 3.8), (33, 3.4)): kuppel(x, 38, h, r, lead, .92, .06)
    minaret(P, 18.5, 36, 53, 2.1); minaret(P, 37, 58, 64, 2.4)
    # aufgespannte Schirme auf dem Vorplatz
    white = mat('schirm', (.93, .89, .82), .7); blue = mat('blau', (.10, .22, .42), .6)
    def schirm(x, y, s=1.0):
        lathe([(.42, 0), (.42, 1.2), (.26, 1.4), (.22, 8.2), (.5, 9.6)], gold if False else marble, (x, y, 0), 16)
        S = 5.3 * s; z0, z1 = 9.4, 13.6; N = 8; v = [(0, 0, z0)]; ring_ = []
        for i in range(N * 6):
            a = 2 * math.pi * i / (N * 6); c, d = math.cos(a), math.sin(a); k = S / max(abs(c), abs(d)); ring_.append((c * k, d * k))
        M = 7
        for j in range(1, M + 1):
            t = j / M
            for cx, cy in ring_: v.append((cx * t, cy * t, z0 + (z1 - z0) * (t ** .62)))
        n = len(ring_); f = [(0, 1 + i, 1 + (i + 1) % n) for i in range(n)]
        for j in range(M - 1):
            for i in range(n): a = 1 + j * n + i; b = 1 + j * n + (i + 1) % n; f.append((a, a + n, b + n, b))
        o = mesh('schirm', v, f, white); o.location = (x, y, 0); o.data.materials.append(blue)
        for p in o.data.polygons:
            p.use_smooth = True
            if p.index >= n * (M - 2) and p.index < n * (M - 1): p.material_index = 1
        for a in range(4): sphere((x + .5 * math.cos(a * math.pi / 2), y + .5 * math.sin(a * math.pi / 2), 7.6), .28, lit)
    for x, y in ((-21, 6), (-9.5, 6), (13.5, 6), (25, 6), (-26, -9), (30, -9)): schirm(x, y)
    random.seed(9); pts = [(random.uniform(-24, 26), random.uniform(-14, 19), 0) for _ in range(130)]
    pilgrims(pts, mat('w', (.92, .90, .86), .8), mat('d', (.05, .05, .07), .8), mat('sk', (.45, .29, .2), .7))
    if NIGHT:
        for x in (-22, -8, 8, 22): light((x, 4, 9), (x, 24, 4), 1500, 3, (1, .80, .56))
        light((4, 10, 26), (4.5, 38, 20), 9000, 6, (.80, 1, .82))
    camera((1.5, -45, 6.2), (1.5, 24, 16.8), 32)

def star8(r, k=.765):
    p = []
    for i in range(16):
        a = math.pi * i / 8 + math.pi / 8 * 0; q = r if i % 2 == 0 else r * k; p.append((q * math.cos(a), q * math.sin(a)))
    return p

def fes():
    """Hufeisenbogen in einer Wand aus einzeln gesetzten, glasierten Zellij-Steinen. Der Himmel steht im Bogen."""
    stage(1.0, sun=(38, -34), sun_e=4.4, sun_col=(1, .90, .76))
    def glaze(n, c, r=.09): m = mat(n, c, r, bump=(1.6, .05)); return m
    cols = dict(b=glaze('b', (.010, .060, .30)), t=glaze('t', (.004, .25, .24)), g=glaze('g', (.012, .20, .08)), y=glaze('y', (.72, .36, .035)), w=glaze('w', (.86, .83, .74)), k=glaze('k', (.018, .018, .022)))
    plaster = mat('gips', (.86, .79, .68), .75, bump=(6, .15)); cedar = mat('zeder', (.17, .062, .022), .45, bump=(3, .3)); brass = mat('messing', (.80, .52, .18), .25, 1); fuge = mat('fuge', (.62, .57, .50), .8)
    W2, H2 = 10.5, 21; w, spring = 13.2, 5.2; op = outline('horseshoe', w, spring, 40)
    R = w / 2 * 1.16; cz = spring + math.sqrt(R * R - (w / 2) ** 2)
    def inside(x, z, m): return (abs(x) < w / 2 + m and z < cz) or math.hypot(x, z - cz) < R + m
    plate([[(-W2 - 6, -2), (W2 + 6, -2), (W2 + 6, H2 + 4), (-W2 - 6, H2 + 4)], op], .5, fuge, (0, .30, 0))
    # Achtstern-Muster: Stern, Kreuz, kleine Quadrate
    s = 1.18; r = s / 2 / math.cos(math.pi / 8) * .99
    def piece(pts, m, d=.16): return plate([pts], d, m, (0, 0, -99), 0, .022)
    sq2 = math.sqrt(2)
    st = [(q * math.cos(a), q * math.sin(a)) for i in range(16) for a in [math.pi * i / 8] for q in [(s * .5 if i % 2 == 0 else s * .5 * .7654)]]
    st = [(x * .965, z * .965) for x, z in st]
    # Kreuz zwischen vier Sternen (Luecke des Musters)
    h_ = s * .5; q = h_ * .7654; a1 = (q * math.cos(math.pi / 8), q * math.sin(math.pi / 8)); d1 = h_ * math.cos(math.pi / 4)
    cr = []
    for k in range(4):
        rot = k * math.pi / 2
        loc = [(h_ - a1[0] - .0, h_ - a1[1] + 0), (h_ - d1, h_ - d1), (h_ - a1[1], h_ - a1[0])]
        # Punkte relativ zur Kreuzmitte (Ecke der Zelle)
        for x, z in ((-(h_ - a1[0]), -(h_ - a1[1]) ), (-(h_ - d1), -(h_ - d1)), (-(h_ - a1[1]), -(h_ - a1[0]))):
            cr.append((x * math.cos(rot) - z * math.sin(rot), x * math.sin(rot) + z * math.cos(rot)))
        x, z = 0, -h_; cr.append((x * math.cos(rot) - z * math.sin(rot), x * math.sin(rot) + z * math.cos(rot)))
    cr = [(x * .955, z * .955) for x, z in cr]
    P1 = {c: piece(st, cols[c]) for c in 'btgyk'}; P2 = piece(cr, cols['w'], .14)
    core = piece([(x * .42, z * .42) for x, z in st], cols['w'], .20); core2 = piece([(x * .42, z * .42) for x, z in st], cols['y'], .20)
    random.seed(3); nx, nz = 14, 21
    for i in range(-nx, nx + 1):
        for j in range(-1, nz):
            x, z = i * s, j * s
            jx = lambda: random.uniform(-.018, .018)
            def put(o, x, z, y=0):
                c = o.copy(); c.location = (x, y + jx(), z); c.rotation_euler = (math.pi / 2 + jx() * .9, jx() * .4, jx() * .9); bpy.context.collection.objects.link(c)
            if not inside(x, z, 1.25):
                ring_ = max(abs(i) % 4, abs(j) % 4); key = 'b' if (i + j) % 2 == 0 else ('t' if (i // 2 + j // 2) % 2 else 'g'); put(P1[key], x, z); put(core if key != 'b' else core2, x, z, -.03)
            if not inside(x + s / 2, z + s / 2, 1.2): put(P2, x + s / 2, z + s / 2)
    # Bogenrahmen: Gips, Keilsteine im Wechsel, Messinglinie
    def band(r0, r1, m, y, d):
        n = 72; a0 = -math.acos((w / 2) / R); A = [a0 + (math.pi - 2 * a0) * i / n for i in range(n + 1)]
        o = [(-r1 * math.cos(a), cz + r1 * math.sin(a)) for a in A]; i_ = [(-r0 * math.cos(a), cz + r0 * math.sin(a)) for a in A]
        e = r1 - r0
        return plate([[(-w / 2 - e, -2), (-w / 2 - e, i_[0][1])] + o + [(w / 2 + e, i_[0][1]), (w / 2 + e, -2), (w / 2, -2), (w / 2, i_[-1][1])] + i_[::-1] + [(-w / 2, i_[0][1]), (-w / 2, -2)]], d, m, (0, y, 0), 0, .02)
    band(R, R + 1.15, plaster, -.10, .9); band(R + 1.02, R + 1.17, brass, -.62, .16)
    n = 31; a0 = -math.acos((w / 2) / R)
    for i in range(n):
        a = a0 + (math.pi - 2 * a0) * (i + .5) / n; da = (math.pi - 2 * a0) / n * .43; r0, r1 = R + .14, R + .90
        plate([[(-r0 * math.cos(a - da), r0 * math.sin(a - da)), (-r1 * math.cos(a - da), r1 * math.sin(a - da)), (-r1 * math.cos(a + da), r1 * math.sin(a + da)), (-r0 * math.cos(a + da), r0 * math.sin(a + da))]], .14, cols['b' if i % 2 else 'y'], (0, -.60, cz), 0, .02)
    # Boden und Bruestung unten
    box((0, -3, -1.6), (40, 9, 1.0), cedar, .06)
    # Messinglaterne im Bogen, rechts
    if True:
        lx, lz = 0, 0
    if NIGHT:
        light((-9, -9, 14), (-6, 0, 10), 900, 1.2, (1, .72, .40)); light((9, -9, 14), (6, 0, 10), 900, 1.2, (1, .72, .40)); light((0, -14, 2), (0, 0, 3), 700, 4, (1, .72, .42))
    camera((0, -30, 9.2), (0, 0, 9.2), 52)

def wueste():
    stage(1.0, sun=(13, 62), sun_e=5.0, sun_col=(1, .62, .40), sky=(.66, .62, .95), sky_e=.55)
    import numpy as np
    sand = mat('sand', (.72, .37, .18), .85)
    nt = sand.node_tree; b = nt.nodes['Principled BSDF']; wv = nt.nodes.new('ShaderNodeTexWave'); wv.inputs['Scale'].default_value = .55; wv.inputs['Distortion'].default_value = 5.5; wv.inputs['Detail'].default_value = 3; wv.inputs['Detail Scale'].default_value = .5
    tc = nt.nodes.new('ShaderNodeTexCoord'); bp = nt.nodes.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = .22; bp.inputs['Distance'].default_value = .5
    nt.links.new(tc.outputs['Object'], wv.inputs['Vector']); nt.links.new(wv.outputs[1], bp.inputs['Height']); nt.links.new(bp.outputs[0], b.inputs['Normal'])
    nx, ny = 420, 420; X = np.linspace(-90, 90, nx); Y = np.linspace(-36, 190, ny); gx, gy = np.meshgrid(X, Y)
    def crest(x0, slope, amp, back, front, curve, ph):
        c = gy - (x0 + slope * gx + curve * np.sin(gx * .045 + ph) * 9); return amp * np.where(c > 0, np.exp(-(c / back) ** 2), np.exp(-(np.abs(c) / front) ** 1.6))
    z = crest(8, .22, 5.0, 16, 9, 1, .3) + crest(46, -.30, 11, 26, 14, 1.1, 1.8) + crest(98, .16, 21, 40, 22, 1.3, .2) + crest(150, -.12, 33, 40, 30, 1.2, 2.4)
    z += .35 * np.sin(gx * .11 + gy * .05) + .25 * np.sin(gy * .17 - gx * .06)
    v = np.stack([gx, gy, z], -1).reshape(-1, 3).tolist(); f = [(j * nx + i, j * nx + i + 1, (j + 1) * nx + i + 1, (j + 1) * nx + i) for j in range(ny - 1) for i in range(nx - 1)]
    o = mesh('duene', v, f, sand)
    for p in o.data.polygons: p.use_smooth = True
    def hz(x, y): return float(z[np.abs(Y - y).argmin(), np.abs(X - x).argmin()])
    # Zelte aus dunklem Ziegenhaar mit roten Streifen, warm erleuchtet
    cloth = mat('zelt', (.045, .022, .018), .9); stripe = mat('streif', (.42, .06, .035), .85); cream = mat('creme', (.80, .66, .48), .85); lit = glow('lit', (1, .55, .20), 1.2, 8); wood = mat('holz', (.12, .06, .03), .7)
    def tent(x, y, s, rot):
        z0 = hz(x, y) - .4; pr = [(-5, .0), (-3.6, 1.7), (-1.9, 2.7), (0, 3.9), (1.9, 2.7), (3.6, 1.7), (5, .0)]; L = 4.2; ca, sa = math.cos(rot), math.sin(rot)
        def T(px, py, pz): return (x + s * (px * ca - py * sa), y + s * (px * sa + py * ca), z0 + s * pz)
        N = 8
        for k in range(N):
            v = [];
            for t in (k / N, (k + 1) / N):
                for a, b_ in pr: sag = .28 * math.sin(math.pi * t) ; v.append(T(a, -L + 2 * L * t, max(0, b_ - sag * (b_ > 0))))
            m = stripe if k in (1, 6) else cream if k in (2, 5) else cloth
            mesh('t', v, [(i, i + 1, i + 8, i + 7) for i in range(6)], m)
        mesh('back', [T(a, L * .9, b_) for a, b_ in pr], [tuple(range(7))], cloth)
        mesh('glow', [T(a * .8, L * .3, b_ * .8) for a, b_ in pr], [tuple(range(7))], lit)
        for a in (-1.9, 1.9): cyl(T(a, -L, 1.35), .07 * s, 2.7 * s, wood, 0, 8)
        sphere(T(0, -L - .1, 2.6), .2 * s, lit)
    tent(9, 24, 1.25, .35); tent(24, 33, 1.05, -.15); tent(-13, 60, 1.2, .5)
    # Dattelpalmen
    leaf = mat('blatt', (.045, .11, .03), .6); bark = mat('rinde', (.17, .095, .05), .9, bump=(4, .6))
    def palm(x, y, h, seed):
        random.seed(seed); z0 = hz(x, y) - .3; bx, by = random.uniform(-1, 1), random.uniform(-.6, .6); n = 14
        for i in range(n): t = i / n; lathe([(.40 - .13 * t, 0), (.33 - .13 * t, h / n * 1.05)], bark, (x + bx * t * t, y + by * t * t, z0 + h * t), 10)
        X_, Y_, Z_ = x + bx, y + by, z0 + h
        for k in range(26):
            a = 2 * math.pi * k / 26 + random.uniform(-.15, .15); up = random.uniform(.0, 1.15); L = random.uniform(3.6, 4.8); v = []; f = []; m = 15
            for i in range(m + 1):
                t = i / m; r = L * t * (1 - .12 * t); zz = math.sin(up) * L * t * .9 - 3.1 * t * t * (1.25 - .55 * up); wd = .62 * math.sin(math.pi * min(1, t * .94 + .06)) ** .6
                c, d = math.cos(a), math.sin(a); v += [(X_ + r * c - wd * d, Y_ + r * d + wd * c, Z_ + zz - .28 * wd), (X_ + r * c, Y_ + r * d, Z_ + zz), (X_ + r * c + wd * d, Y_ + r * d - wd * c, Z_ + zz - .28 * wd)]
            for i in range(m):
                p, q_ = i * 3, i * 3 + 3
                f += [(p, p + 1, q_ + 1 - 0, q_ - 0) if i % 1 else (p, p + 1, q_ + 1), (p + 1, p + 2, q_ + 1)]
            mesh('pl', v, f, leaf)
        for k in range(6): a = k; sphere((X_ + .45 * math.cos(a), Y_ + .45 * math.sin(a), Z_ - .5), .26, mat('dattel%d%d' % (seed, k), (.30, .10, .02), .5))
    palm(1.5, 21, 9.5, 1); palm(-1.8, 25, 7.2, 5); palm(17.5, 27, 10.5, 7); palm(31, 40, 11, 3); palm(-20, 58, 11, 8); palm(-6, 63, 9, 11)
    if NIGHT:
        light((9, 17, 4.5), (9, 10, 2), 500, 1.5, (1, .55, .24)); light((24, 27, 8), (22, 18, 2), 400, 1.5, (1, .55, .24)); light((-13, 53, 14), (-12, 44, 8), 700, 2, (1, .55, .24))
    camera((-4, -34, 11.5), (3, 60, 19), 36)

def laternen():
    """Messinglaternen mit farbigem Glas. Sie haengen von oben ins Bild, dazwischen bleibt Platz fuer Schrift."""
    stage(1.0, sun=(40, 30), sun_e=3.0, sun_col=(1, .85, .7), sky=(.70, .60, .95), sky_e=.7)
    brass = mat('messing', (.80, .50, .16), .22, 1, bump=(5, .06)); dark = mat('dunkel', (.30, .17, .05), .35, 1)
    def glas(n, c): m = mat(n, c, .06, trans=.0, emit=(1.5 if NIGHT else .6)); return m
    G = [glas('rubin', (.85, .03, .07)), glas('saphir', (.03, .13, .85)), glas('smaragd', (.0, .50, .22)), glas('bernstein', (1, .36, .02)), glas('amethyst', (.40, .06, .75))]
    def lantern(x, y, z, s, rot, sides=8, pal=(0, 1, 2, 3)):
        def ring_(r0, r1, h0, h1, m=brass): lathe([(r0 * s, h0 * s), (r1 * s, h1 * s)], m, (x, y, z), sides, False).rotation_euler.z = rot
        ring_(.05, .55, -2.35, -1.95); ring_(.55, .62, -1.95, -1.88); ring_(.62, 1.02, -1.88, -1.45); ring_(1.02, 1.08, -1.45, -1.35); ring_(1.08, 1.02, -1.35, -1.25)
        ring_(1.30, 1.36, 1.05, 1.15); ring_(1.36, 1.28, 1.15, 1.26); ring_(1.28, .70, 1.26, 1.95); ring_(.70, .74, 1.95, 2.02); ring_(.74, .42, 2.02, 2.35)
        lathe([(p * s, (2.35 + q) * s) for p, q in dome(.42, 1.3, .18)], brass, (x, y, z)); sphere((x, y, z + 3.05 * s), .10 * s, brass); sphere((x, y, z - 2.42 * s), .12 * s, brass)
        def pt(k, r, h): a = rot + 2 * math.pi * k / sides; return Vector((x + r * s * math.cos(a), y + r * s * math.sin(a), z + h * s))
        for k in range(sides):
            a, b_ = pt(k, 1.0, -1.25), pt(k + 1, 1.0, -1.25); c, d = pt(k + 1, 1.30, 1.05), pt(k, 1.30, 1.05)
            u = lambda p, q_: a.lerp(b_, p).lerp(d.lerp(c, p), q_)
            nrm = (b_ - a).cross(d - a).normalized()
            def quad(ps, m, off=0): mesh('q', [tuple(u(p, q_) + nrm * off * s) for p, q_ in ps], [tuple(range(len(ps)))], m)
            # Glasfeld: Raute in der Mitte, vier Ecken in anderer Farbe
            quad([(.5, .16), (.9, .5), (.5, .84), (.1, .5)], G[pal[k % len(pal)]])
            for ps in ([(.04, .04), (.5, .04), (.5, .16), (.1, .5), (.04, .5)], [(.96, .04), (.96, .5), (.9, .5), (.5, .16), (.5, .04)], [(.96, .96), (.5, .96), (.5, .84), (.9, .5), (.96, .5)], [(.04, .96), (.04, .5), (.1, .5), (.5, .84), (.5, .96)]): quad(ps, G[pal[(k + 1) % len(pal)]])
            def bar(p0, p1, r):
                A, B = u(*p0) + nrm * .02 * s, u(*p1) + nrm * .02 * s; d_ = B - A
                bpy.ops.mesh.primitive_cylinder_add(vertices=10, radius=r * s, depth=d_.length, location=(A + B) / 2); o = bpy.context.object; o.rotation_euler = d_.to_track_quat('Z', 'Y').to_euler(); fin(o, brass, 0, True)
            bar((0, 0), (0, 1), .06)
            for p0, p1 in (((.5, .14), (.9, .5)), ((.9, .5), (.5, .86)), ((.5, .86), (.1, .5)), ((.1, .5), (.5, .14)), ((.5, 0), (.5, .16)), ((.5, .84), (.5, 1)), ((0, .5), (.1, .5)), ((.9, .5), (1, .5))): bar(p0, p1, .028)
            sphere(tuple(pt(k, 1.12, 1.35)), .07 * s, brass)
        for i in range(60):
            zz = z + (3.35 + i * .30) * s
            if zz > 16: break
            bpy.ops.mesh.primitive_torus_add(location=(x, y, zz), major_radius=.15 * s, minor_radius=.032 * s, major_segments=16, minor_segments=6, rotation=(math.pi / 2, 0, math.pi / 2 * (i % 2))); fin(bpy.context.object, dark, 0, True); bpy.context.object.scale = (1, 1.35, 1)
        if NIGHT:
            l = bpy.data.lights.new('p', 'POINT'); l.energy = 260 * s * s; l.color = (1, .62, .30); l.shadow_soft_size = .3; o = bpy.data.objects.new('p', l); o.location = (x, y - 2.2 * s, z); bpy.context.collection.objects.link(o)
    lantern(-3.55, 0, 3.7, 1.12, .2, 8, (0, 3)); lantern(3.75, -.4, 1.6, 1.34, .5, 8, (1, 2)); lantern(1.75, 7, 5.4, .95, .3, 6, (2, 3)); lantern(-.9, 10, 7.0, .8, .9, 8, (1, 0)); lantern(5.9, 8, 6.4, .9, .2, 6, (0, 4))
    camera((0, -22, 1.7), (0, 0, 1.7), 58)

name = sys.argv[1]
globals()[name](); render(f"{name}-{'nacht' if NIGHT else 'tag'}.png")
