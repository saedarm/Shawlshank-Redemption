"""Makes every sound and song from scratch. Needs numpy, scipy and ffmpeg.  python3 tools/make_sfx.py [sfx|music]"""
import os, subprocess, sys, wave
import numpy as np
from scipy.signal import butter, sosfilt

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets')
SR = 32000
rng = np.random.default_rng(7)

def t(d): return np.arange(int(SR * d)) / SR
def env(n, a=.004, r=None, k=5.0):
    x = np.arange(n) / n; e = np.exp(-k * x); m = max(1, int(a * SR)); e[:m] *= np.linspace(0, 1, m)
    q = min(n, int((r or .01) * SR)); e[-q:] *= np.linspace(1, 0, q); return e
def sweep(f0, f1, d, shape='sin', curve=1.0):
    x = t(d); f = f0 + (f1 - f0) * (x / d) ** curve; p = 2 * np.pi * np.cumsum(f) / SR
    return {'sin': np.sin(p), 'tri': 2 / np.pi * np.arcsin(np.sin(p)), 'sq': np.tanh(3 * np.sin(p)), 'saw': 2 * ((p / (2 * np.pi)) % 1) - 1}[shape]
def noise(d): return rng.uniform(-1, 1, int(SR * d))
def filt(x, lo=None, hi=None):
    if lo: x = sosfilt(butter(2, lo, 'high', fs=SR, output='sos'), x)
    if hi: x = sosfilt(butter(2, hi, 'low', fs=SR, output='sos'), x)
    return x
def mix(*parts):
    n = max(int(o * SR) + len(p) for o, p in parts); y = np.zeros(n)
    for o, p in parts: i = int(o * SR); y[i:i + len(p)] += p
    return y
def tone(f, d, shape='sin', k=5, a=.004): x = sweep(f, f, d, shape); return x * env(len(x), a, k=k)
def hz(m): return 440 * 2 ** ((m - 69) / 12)

def save(name, x, peak=.8):
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    with wave.open(os.path.join(ROOT, 'sfx', name + '.wav'), 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype('<i2').tobytes())

def sfx():
    def e(x, **k): return x * env(len(x), **k)
    save('jump', e(sweep(260, 620, .16, 'tri', .7), k=3), .45)
    save('double', mix((0, e(sweep(380, 900, .14, 'tri', .7), k=3)), (.05, e(sweep(520, 1200, .13, 'sin'), k=3) * .5)), .45)
    save('land', mix((0, e(sweep(150, 60, .1), k=6)), (0, e(filt(noise(.07), 300, 1800), k=8) * .4)), .5)
    save('board', mix(*[(i * .07, e(filt(noise(.05), 500, 2500), k=8)) for i in range(3)], (0, e(sweep(300, 480, .2, 'tri'), k=3) * .5)), .4)
    save('swing', e(filt(noise(.2), 500, 3500) * np.sin(np.pi * t(.2) / .2) ** 2, k=1), .5)
    save('whack', mix((0, e(sweep(320, 70, .18, 'tri', .5), k=5)), (0, e(filt(noise(.1), 700, 6000), k=9) * .8), (.02, tone(620, .12, 'sq', 9) * .25)), .9)
    save('clang', mix(*[(0, tone(f, .6, 'sin', 6) * g) for f, g in ((523, 1), (1244, .7), (1871, .5), (2790, .35))], (0, e(filt(noise(.03), 2000), k=6) * .7)), .6)
    save('bump', mix((0, e(sweep(190, 55, .28, 'sq', .6), k=4) * .7), (0, e(filt(noise(.16), 150, 1400), k=6)), (.08, e(sweep(420, 210, .2, 'tri'), k=4) * .4)), .85)
    save('candy', mix((0, tone(1175, .09, 'tri', 5)), (.045, tone(1568, .12, 'tri', 6))), .38)
    save('ready', mix(*[(i * .07, tone(hz(m), .22, 'tri', 5)) for i, m in enumerate((72, 76, 79, 84))]), .5)
    save('moment', mix((0, e(sweep(900, 110, .9, 'sin', .5), k=2)), (0, e(filt(noise(.9), 200, 1500), k=3) * .25), (.5, tone(98, .7, 'tri', 4) * .8)), .7)
    save('tick', tone(1400, .04, 'sin', 8), .3)
    save('yarn', e(filt(noise(.05), 1500, 5000), k=6), .2)
    save('strike', mix((0, e(sweep(500, 90, .13, 'tri', .5), k=6)), (0, e(filt(noise(.08), 900, 7000), k=8)), (0, tone(880, .1, 'sq', 9) * .3)), .85)
    save('perfect', mix(*[(i * .09, tone(hz(m), .45, 'tri', 4) + tone(hz(m + 12), .45, 'sin', 7) * .4) for i, m in enumerate((67, 72, 76, 79, 84))]), .65)
    save('fell', e(sweep(900, 130, .8, 'tri', .8) * (1 + .15 * np.sin(2 * np.pi * 9 * t(.8))), k=1.2, r=.1), .55)
    save('caught', mix((0, e(filt(noise(.25), 400, 3000), k=4)), *[(.15 + i * .17, tone(hz(m), .3, 'sq', 3) * .5) for i, m in enumerate((63, 62, 61, 60))]), .6)
    d = 1.0; x = t(d); chop = (np.sin(2 * np.pi * 12 * x) * .5 + .5) ** 3
    save('chopper', filt(rng.uniform(-1, 1, len(x)), 60, 700) * chop + np.sin(2 * np.pi * 70 * x) * chop * .5, .7)
    save('zip', mix((0, e(sweep(500, 1700, 1.1, 'saw', .8), k=.6, r=.2) * .25), (0, e(filt(noise(1.1), 1800, 7000), k=.5, r=.2) * .6)), .4)
    save('dentures', mix((0, e(sweep(700, 300, .09, 'sq'), k=4) * .6), *[(.05 + i * .045, e(filt(noise(.02), 2000, 8000), k=5)) for i in range(3)]), .45)
    save('splat', mix((0, e(filt(noise(.16), 200, 2500), k=6)), (.02, tone(330, .15, 'sq', 8) * .3), (.05, tone(1900, .1, 'sin', 9) * .3)), .65)
    save('crash', mix((0, e(filt(noise(.4), 120, 5000), k=6)), (0, e(sweep(140, 45, .3, 'sq'), k=4)), (.05, tone(1600, .3, 'sin', 7) * .25), (.09, tone(2350, .3, 'sin', 7) * .2)), .9)
    save('latch', mix((0, e(sweep(240, 480, .12, 'sq'), k=2) * .6), (.12, e(sweep(480, 240, .16, 'sq'), k=3) * .6)), .55)
    save('shook', mix((0, e(sweep(300, 1100, .3, 'tri'), k=2)), (.1, e(filt(noise(.2), 800, 4000), k=5) * .5)), .6)
    save('lane', e(filt(noise(.12), 900, 4500) * np.sin(np.pi * t(.12) / .12), k=1), .25)
    save('ramp', mix((0, e(sweep(180, 760, .4, 'saw', .7), k=2) * .4), (0, e(filt(noise(.3), 700, 4000), k=4) * .5)), .55)
    save('launch', mix((0, e(sweep(160, 1400, .95, 'saw', 1.4), k=.8, r=.2) * .4), (0, e(filt(noise(.95), 500, 6000), k=.8, r=.2) * .6)), .6)
    save('cake_up', mix((0, tone(659, .12, 'tri', 4)), (.1, tone(880, .16, 'tri', 4))), .5)
    save('bingo_up', mix((0, tone(330, .12, 'sq', 4)), (.1, tone(247, .16, 'sq', 4))), .4)
    save('return', mix((0, e(sweep(400, 1300, .18, 'tri'), k=3)), (0, e(filt(noise(.09), 600, 5000), k=7))), .8)
    save('boss_hit', mix((0, e(filt(noise(.25), 200, 3000), k=6)), (0, e(sweep(700, 180, .35, 'sq', .5), k=3) * .5)), .85)
    save('boss_down', mix(*[(i * .16, e(filt(noise(.35), 80, 2500), k=5) * (1 - i * .12)) for i in range(5)], (0, e(sweep(800, 70, 1.1, 'sq', .6), k=2) * .4), *[(.9 + i * .11, tone(hz(m), .4, 'tri', 4) * .8) for i, m in enumerate((72, 76, 79, 84))]), .9)
    save('unlock', mix(*[(i * .08, tone(hz(m), .4, 'tri', 4)) for i, m in enumerate((60, 64, 67, 72, 76, 79))]), .6)
    save('count', tone(660, .12, 'tri', 5), .5); save('go', tone(990, .3, 'tri', 4), .55)
    save('ui_select', mix((0, tone(660, .07, 'tri', 4)), (.05, tone(990, .1, 'tri', 5))), .4)
    save('ui_back', mix((0, tone(740, .06, 'tri', 4)), (.045, tone(494, .09, 'tri', 5))), .32)
    save('ui_error', mix((0, tone(140, .06, 'sq', 2)), (.09, tone(140, .07, 'sq', 2))), .35)
    save('ui_slider', tone(800, .03, 'sin', 5), .25)

# ---------------------------------------------------------------- music
class Song:
    """A loop. Tails that run past the end are added back to the start, so it repeats without a gap."""
    def __init__(s, bpm, bars, beats=4):
        s.b = 60 / bpm; s.n = int(SR * s.b * beats * bars); s.y = np.zeros((s.n, 2)); s.beats = beats
    def put(s, beat, x, vol=1.0, pan=0.0):
        i = int(beat * s.b * SR) % s.n; idx = (np.arange(len(x)) + i) % s.n
        np.add.at(s.y[:, 0], idx, x * vol * min(1, 1 - pan)); np.add.at(s.y[:, 1], idx, x * vol * min(1, 1 + pan))
    def save(s, name, peak=.8):
        y = np.tanh(s.y / (np.percentile(np.abs(s.y), 99.7) + 1e-9) * .8); y = y / np.max(np.abs(y)) * peak
        raw = os.path.join('/tmp', name + '.wav')
        with wave.open(raw, 'wb') as w:
            w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((y * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', raw, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(ROOT, 'music', name + '.ogg')], check=True)
        print(name, round(s.n / SR, 1), 's')

def bass(m, d): x = sweep(hz(m), hz(m), d, 'tri') + .35 * sweep(hz(m) * 2, hz(m) * 2, d); return filt(x, None, 900) * env(len(x), .006, .03, 2.2)
def organ(m, d):
    x = t(d); f = hz(m); v = 1 + .004 * np.sin(2 * np.pi * 6 * x)
    y = sum(g * np.sin(2 * np.pi * f * h * x * 1) for h, g in ((1, 1), (2, .6), (3, .35), (4, .25))) * v; return y * env(len(y), .008, .03, 1.2)
def vibes(m, d): x = t(d); f = hz(m); y = np.sin(2 * np.pi * f * x) + .3 * np.sin(2 * np.pi * f * 4 * x) * np.exp(-14 * x); return y * (1 + .25 * np.sin(2 * np.pi * 5 * x)) * env(len(y), .003, .05, 4)
def horn(m, d):
    x = t(d); f = hz(m) * (1 + .005 * np.sin(2 * np.pi * 5.5 * x) * np.minimum(1, x * 5)); p = 2 * np.pi * np.cumsum(f) / SR
    y = sum(np.sin(p * h) / h ** .9 for h in range(1, 8)); y = filt(y, 250, 2600); return y * env(len(y), .015, .04, 1.1)
def twang(m, d): x = t(d); f = hz(m); y = sum(np.sin(2 * np.pi * f * h * x) * np.exp(-h * 2.2 * x) / h for h in range(1, 10)); return np.tanh(2.2 * y) * env(len(y), .002, .04, 2.6)
def pipe(m, d): x = t(d); f = hz(m); y = np.tanh(1.5 * np.sin(2 * np.pi * f * x)) + .4 * np.sin(2 * np.pi * 2 * f * x); return y * (1 + .12 * np.sin(2 * np.pi * 7 * x)) * env(len(y), .012, .03, 1.0)
KICK = lambda: sweep(130, 45, .2, 'sin', .5) * env(int(SR * .2), .002, k=5)
SNARE = lambda: (filt(noise(.18), 900, 8000) + .5 * sweep(220, 160, .18)) * env(int(SR * .18), .001, k=6)
BRUSH = lambda: filt(noise(.14), 2500, 9000) * env(int(SR * .14), .01, k=5)
RIDE = lambda: (filt(noise(.22), 6000) + .2 * tone(5200, .22, 'sin', 4)) * env(int(SR * .22), .001, k=6)
HAT = lambda: filt(noise(.05), 7000) * env(int(SR * .05), .001, k=6)

def line(s, inst, notes, start=0, vol=.3, pan=0, up=0, short=.92):
    """notes: (midi or None, beats)"""
    b = start
    for m, d in notes:
        if m is not None: s.put(b, inst(m + up, max(.08, d * s.b * short)), vol, pan)
        b += d
    if abs((b - start) / 4 - round((b - start) / 4)) > .01: print('melody is', b - start, 'beats, not whole bars')

def menu():
    s = Song(104, 16)  # a slow bossa, like a waiting room
    ch = [(48, (64, 67, 71, 74)), (57, (64, 67, 72, 76)), (50, (65, 69, 72, 76)), (55, (65, 69, 71, 76)),
          (52, (62, 67, 71, 74)), (57, (61, 67, 70, 76)), (50, (65, 69, 72, 77)), (55, (65, 71, 74, 77))]
    for bar in range(16):
        r, c = ch[bar % 8]; b = bar * 4
        for o, n in ((0, r - 12), (1.5, r - 12), (2, r - 5), (3.5, r - 5)): s.put(b + o, bass(n, .4), .5)
        for o in (.5, 1.5, 3): 
            for i, n in enumerate(c): s.put(b + o, organ(n, .16), .06, -.35 + .2 * i)
        for o in np.arange(0, 4, .5): s.put(b + o, HAT(), .10 if o % 1 else .16, .3)
        for o in ((0, 1.5, 3) if bar % 2 == 0 else (1, 2.5)): s.put(b + o, tone(1900, .03, 'sq', 8), .12, -.4)
    a = [(76, 1.5), (74, .5), (71, 1), (67, 1), (69, 2), (None, 1), (72, 1), (77, 1.5), (76, .5), (72, 1), (69, 1), (71, 3), (None, 1),
         (79, 1.5), (78, .5), (74, 1), (71, 1), (76, 1), (73, 1), (70, 1), (67, 1), (69, 1.5), (72, .5), (77, 1), (76, 1), (74, 2), (71, 2)]
    line(s, vibes, a, 0, .34, .1); line(s, vibes, a, 32, .26, .1); line(s, vibes, [(m and m - 5, d) for m, d in a], 32, .12, -.3)
    s.save('menu', .7)

def roof():
    s = Song(176, 24); sw = 2 / 3  # fast swing in A minor
    prog = [57, 57, 50, 57, 52, 57, 53, 52] ; third = {57: 60, 50: 53, 52: 56, 53: 57}
    for bar in range(24):
        r = prog[bar % 8]; nx = prog[(bar + 1) % 8]; b = bar * 4; th = third[r]
        for i, n in enumerate((r, th, r + 7, nx + (1 if nx <= r else -1))): s.put(b + i, bass(n - 12, s.b * .95), .62)
        for i in range(4): s.put(b + i, RIDE(), .15, .35); 
        s.put(b + 1 + sw, RIDE(), .11, .35); s.put(b + 3 + sw, RIDE(), .11, .35)
        s.put(b, KICK(), .5); s.put(b + 2, KICK(), .35); s.put(b + 1, SNARE(), .26); s.put(b + 3, SNARE(), .3)
        if bar % 8 == 7:
            for o in (2, 2 + 1 / 3, 2 + 2 / 3, 3, 3 + 1 / 3, 3 + 2 / 3): s.put(b + o, SNARE(), .28)
        for o in (sw, 2 + sw) if bar % 2 == 0 else (1, 2 + sw):
            for n in (th + 12, r + 19, r + 22): s.put(b + o, organ(n, .13), .10, -.35)
    h = [(None, sw), (69, 1 - sw), (72, sw), (74, 1 - sw), (76, 1), (72, 1), (69, 1.5), (None, 2.5),
         (None, sw), (74, 1 - sw), (77, sw), (76, 1 - sw), (74, 1), (72, 1), (69, 2), (None, 2),
         (71, sw), (74, 1 - sw), (76, 1), (80, 1), (76, 1), (81, 1.5), (76, .5), (72, 2),
         (77, sw), (76, 1 - sw), (74, sw), (72, 1 - sw), (74, 1), (77, 1), (76, 2), (68, 1), (71, 1)]
    line(s, horn, h, 0, .30, .1); line(s, horn, h, 64, .28, .1); line(s, horn, [(m and m - 5, d) for m, d in h], 64, .15, -.2)
    k = [(81, sw), (79, 1 - sw), (76, sw), (74, 1 - sw), (76, 1), (None, 1), (81, sw), (79, 1 - sw), (76, sw), (74, 1 - sw), (72, 1), (None, 1),
         (77, sw), (74, 1 - sw), (70, 1), (69, 2), (72, sw), (74, 1 - sw), (75, sw), (76, 1 - sw), (69, 2),
         (80, 1), (76, 1), (71, 1), (68, 1), (69, 1), (72, 1), (76, 1), (81, 1), (77, 2), (72, 2), (71, 1), (74, 1), (76, 2)]
    line(s, vibes, k, 32, .42, -.15)
    s.save('roof', .8)

def street():
    s = Song(184, 24)  # twelve bars of rock and roll in E, twice
    prog = [40, 40, 40, 40, 45, 45, 40, 40, 47, 45, 40, 47]
    for bar in range(24):
        r = prog[bar % 12]; b = bar * 4
        for i, n in enumerate((0, 4, 7, 9, 10, 9, 7, 4)): s.put(b + i * .5, bass(r + n, s.b * .48), .55)
        for i in range(8):
            for n in ((r + 12, r + 19) if (i // 2) % 2 == 0 else (r + 12, r + 21)): s.put(b + i * .5, twang(n, s.b * .42), .13, -.4)
        for i in range(8): s.put(b + i * .5, HAT(), .16, .3)
        s.put(b, KICK(), .6); s.put(b + 2, KICK(), .5); s.put(b + 2.5, KICK(), .4); s.put(b + 1, SNARE(), .42); s.put(b + 3, SNARE(), .42)
        if bar % 12 == 11:
            for o in np.arange(2, 4, .5): s.put(b + o, SNARE(), .4)
    a = [(76, .5), (79, .5), (80, .5), (83, .5), (85, .5), (83, .5), (80, 1), (76, .5), (79, .5), (80, 1), (None, 2)] * 2
    c = [(81, .5), (84, .5), (85, .5), (88, .5), (90, .5), (88, .5), (85, 1), (81, .5), (84, .5), (85, 1), (None, 2)]
    d = [(83, 1), (80, .5), (83, .5), (87, 1), (83, 1), (81, 1), (85, .5), (88, .5), (85, 1), (81, 1), (80, .5), (83, .5), (88, 1), (None, 2), (83, .5), (83, .5), (87, 1), (83, 2)]
    line(s, twang, a + c + a[:11] + d, 0, .30, .2, -12)
    line(s, pipe, a + c + a[:11] + d, 48, .16, .2); line(s, twang, a + c + a[:11] + d, 48, .20, -.1, -12)
    s.save('street', .8)

def boss():
    s = Song(152, 24)  # a circus march gone wrong, D minor
    ch = [(38, (62, 65, 69)), (38, (62, 65, 69)), (45, (61, 64, 67)), (45, (61, 64, 67)), (43, (62, 67, 70)), (38, (62, 65, 69)), (45, (61, 64, 69)), (38, (62, 65, 69))]
    for bar in range(24):
        r, c = ch[bar % 8]; b = bar * 4
        for i, n in ((0, r), (2, r + 7 - (12 if r > 42 else 0))): s.put(b + i, bass(n, s.b * .9), .75)
        for i in (1, 3):
            for n in c: s.put(b + i, pipe(n, .14), .08, -.3)
            s.put(b + i, SNARE(), .3)
        for i in (0, 2): s.put(b + i, KICK(), .6)
        for i in (1.5, 1.75, 3.5, 3.75): s.put(b + i, SNARE(), .13, .2)
        if bar % 4 == 3:
            for o in np.arange(2, 4, .25): s.put(b + o, SNARE(), .2 + .05 * o, .2)
    a = [(74, .5), (73, .5), (74, .5), (76, .5), (77, 1), (74, 1), (69, .5), (68, .5), (69, .5), (71, .5), (74, 1), (69, 1),
         (76, .5), (75, .5), (76, .5), (77, .5), (79, 1), (76, 1), (73, .5), (72, .5), (73, .5), (76, .5), (69, 2),
         (82, 1), (79, .5), (74, .5), (79, 1), (82, 1), (81, 1), (77, .5), (74, .5), (77, 1), (81, 1), (79, .5), (77, .5), (76, .5), (73, .5), (76, 1), (69, 1), (74, 2), (None, 2)]
    line(s, pipe, a, 0, .20, .15); line(s, pipe, a, 32, .17, .15); line(s, horn, a, 32, .24, -.2, -12); line(s, horn, a, 64, .30, -.1, -12); line(s, vibes, a, 64, .3, .3, 12)
    s.save('boss', .8)

if __name__ == '__main__':
    for d in ('sfx', 'music'): os.makedirs(os.path.join(ROOT, d), exist_ok=True)
    what = sys.argv[1] if len(sys.argv) > 1 else 'all'
    if what in ('all', 'sfx'): sfx()
    if what in ('all', 'music'): menu(); roof(); street(); boss()
