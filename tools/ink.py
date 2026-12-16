from PIL import Image
import numpy as np, sys
from scipy import ndimage as ndi
f=sys.argv[1]
im=np.array(Image.open(f).convert('RGB')).astype(int)
bg=np.array([244,245,248])
# "ink": pixels that are far from both white and bg => text/graphics ; use luminance < 200 or saturated
lum=im.mean(axis=2)
sat=im.max(axis=2)-im.min(axis=2)
mask=(lum<190)|(sat>60)
# dilate horizontally to merge glyphs into words/lines
lab,n=ndi.label(ndi.binary_dilation(mask,structure=np.ones((3,25))))
objs=ndi.find_objects(lab)
out=[]
for i,s in enumerate(objs):
    y0,y1=s[0].start,s[0].stop-1; x0,x1=s[1].start,s[1].stop-1
    sub=mask[y0:y1+1,x0:x1+1]
    ys=np.where(sub.any(axis=1))[0]; xs=np.where(sub.any(axis=0))[0]
    if len(ys)==0: continue
    c=im[y0+ys[0]:y0+ys[-1]+1, x0+xs[0]:x0+xs[-1]+1].reshape(-1,3)
    m=mask[y0+ys[0]:y0+ys[-1]+1, x0+xs[0]:x0+xs[-1]+1].reshape(-1)
    col=c[m].mean(axis=0).astype(int) if m.any() else None
    out.append((y0+ys[0],y0+ys[-1],x0+xs[0],x0+xs[-1],tuple(col)))
for o in sorted(out): print("y %d-%d (h%d) x %d-%d (w%d) col %s"%(o[0],o[1],o[1]-o[0]+1,o[2],o[3],o[3]-o[2]+1,o[4]))
