"""Schreibt ScenePaths.kt aus den Wegen, die tawaf.py und sai.py berechnet haben: python paths.py <Zieldatei>"""
import json, os, sys
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', '')
T, S = json.load(open(OUT + 'tawaf.json')), json.load(open(OUT + 'sai.json'))
TOP, BOTTOM, HEIGHT = 120, 520, 680  # Zuschnitt des Sa'i-Bilds, siehe pack.py
crop = lambda y: round((y * HEIGHT - TOP) / (BOTTOM - TOP), 4)
same = lambda y: y
def points(p, f, step):
    v = [c for q in p[::step] for c in (q[0], f(q[1]), q[2])]
    return '\n'.join('        ' + ', '.join(f'{x}f' for x in v[i:i + 18]) + ',' for i in range(0, len(v), 18))
def marks(d, names, f): return ', '.join(f"Offset({d['labels'][k][0]}f, {f(d['labels'][k][1])}f)" for k in names)
open(sys.argv[1], 'w').write(f'''package de.elmouddene.umrah.ui

import androidx.compose.ui.geometry.Offset

/**
 * Wege in den gerenderten Bildern, je Punkt x, y (0..1, links oben) und 1 = sichtbar oder 0 = von der Kaaba verdeckt.
 * Erzeugt mit art/guide3d/paths.py aus derselben Kamera wie das Bild. Nicht von Hand aendern.
 */
internal object ScenePaths {{
    val tawaf = floatArrayOf(
{points(T['path'], same, 2)}
    )
    val saiOut = floatArrayOf(
{points(S['out'], crop, 3)}
    )
    val saiBack = floatArrayOf(
{points(S['back'], crop, 3)}
    )

    /** Schwarzer Stein, Tuer, Hijr Ismail, jemenitische Ecke, Maqam Ibrahim. */
    val tawafMarks = listOf({marks(T, ['blackStone', 'door', 'hijr', 'yemeni', 'maqam'], same)})

    /** Safa, gruener Bereich, Marwa. */
    val saiMarks = listOf({marks(S, ['safa', 'green', 'marwa'], crop)})
}}
''')
