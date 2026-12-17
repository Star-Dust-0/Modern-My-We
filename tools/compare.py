"""Pixel comparison between a design render and an emulator screenshot.

Usage: compare.py SPEC.png ACTUAL.png OUT_PREFIX
Prints ink-object boxes (spec vs actual) and writes a side-by-side + difference image.
"""
import sys
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

spec_p, act_p, out = sys.argv[1:4]
A = Image.open(spec_p).convert("RGB")
B = Image.open(act_p).convert("RGB")
if B.size != A.size:
    print("SIZE MISMATCH", A.size, B.size)
    B = B.resize(A.size)
a = np.array(A).astype(int)
b = np.array(B).astype(int)


def objects(im):
    lum = im.mean(axis=2)
    sat = im.max(axis=2) - im.min(axis=2)
    mask = (lum < 190) | (sat > 60)
    mask[:100] = False  # status bar is the system's
    mask[2330:] = False
    lab, n = ndi.label(ndi.binary_dilation(mask, structure=np.ones((3, 25))))
    res = []
    for s in ndi.find_objects(lab):
        sub = mask[s]
        ys = np.where(sub.any(axis=1))[0]
        xs = np.where(sub.any(axis=0))[0]
        if len(ys) == 0:
            continue
        res.append((s[0].start + ys[0], s[0].start + ys[-1], s[1].start + xs[0], s[1].start + xs[-1]))
    return sorted(res)


oa, ob = objects(a), objects(b)
print("spec objects %d, actual objects %d" % (len(oa), len(ob)))
used = set()
print("%-30s %-30s %s" % ("spec y0-y1 x0-x1 (h,w)", "actual", "d(left,top,w,h)"))
for (y0, y1, x0, x1) in oa:
    cy, cx = (y0 + y1) / 2, (x0 + x1) / 2
    best, bd = None, 1e9
    for j, (v0, v1, w0, w1) in enumerate(ob):
        if j in used:
            continue
        d = abs((v0 + v1) / 2 - cy) + abs((w0 + w1) / 2 - cx) * 0.5
        if d < bd:
            best, bd = j, d
    if best is None or bd > 120:
        print("%-30s MISSING" % ("y%d-%d x%d-%d (%d,%d)" % (y0, y1, x0, x1, y1 - y0 + 1, x1 - x0 + 1)))
        continue
    used.add(best)
    v0, v1, w0, w1 = ob[best]
    print("%-30s %-30s dL%+d dT%+d dW%+d dH%+d" % (
        "y%d-%d x%d-%d (%d,%d)" % (y0, y1, x0, x1, y1 - y0 + 1, x1 - x0 + 1),
        "y%d-%d x%d-%d (%d,%d)" % (v0, v1, w0, w1, v1 - v0 + 1, w1 - w0 + 1),
        w0 - x0, v0 - y0, (w1 - w0) - (x1 - x0), (v1 - v0) - (y1 - y0)))
for j, o in enumerate(ob):
    if j not in used:
        print("EXTRA actual y%d-%d x%d-%d" % o)

diff = np.abs(a - b).sum(axis=2)
diff[:100] = 0
print("mean abs diff (below status bar): %.2f / 765, pixels >60: %.2f%%" % (diff.mean(), 100.0 * (diff > 60).mean()))
heat = np.clip(diff * 2, 0, 255).astype(np.uint8)
W, H = A.size
sheet = Image.new("RGB", (W * 3, H), "white")
sheet.paste(A, (0, 0))
sheet.paste(B, (W, 0))
sheet.paste(Image.fromarray(255 - heat).convert("RGB"), (W * 2, 0))
sheet.save(out + "_compare.png")
# 50% blend overlay
Image.blend(A, B, 0.5).save(out + "_overlay.png")
