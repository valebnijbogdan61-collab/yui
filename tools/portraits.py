import sys, math; sys.path.insert(0,'/home/claude/proj/tools')
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
import preview
A='/home/claude/proj/app/src/main/assets/'
def render(fn, cx, cy, half, tint, out, bright=1.0):
    tris=preview.load(fn); S=256; img=Image.new('RGB',(S,S),(10,10,16)); d=ImageDraw.Draw(img)
    scale=S/(2*half); polys=[]
    for P,I,col,em in tris:
        for t in I:
            a,b,c=P[t[0]],P[t[1]],P[t[2]]
            if max(a[1],b[1],c[1])<cy-half or min(a[1],b[1],c[1])>cy+half: continue
            n=np.cross(b-a,c-a); nn=np.linalg.norm(n)+1e-9; n=n/nn
            if n[2]<-0.1: continue
            sh=0.35+0.65*max(0,n@np.array([0.3,0.5,0.8])/np.linalg.norm([0.3,0.5,0.8]))
            if fn=='monster.glb': base=np.array([0.62,0.45,0.42])
            else: base=np.array(col)
            rgb=np.clip((base*sh*bright+np.array(em))*np.array(tint),0,1)
            z=(a[2]+b[2]+c[2])/3
            polys.append((z,[(S/2+p[0]*scale,S/2-(p[1]-cy)*scale) for p in (a,b,c)],tuple(int(v*255) for v in rgb)))
    polys.sort(key=lambda x:x[0])
    for z,pts,c in polys: d.polygon(pts,fill=c)
    img=img.filter(ImageFilter.GaussianBlur(0.6)); img.save(out)
render('monster.glb',0,2.12,0.26,(0.45,0.8,1.9),A+'portrait_blue.png',1.5)
render('mutant.glb',0,3.35,0.8,(1,1,1),A+'portrait_mutant.png',1.3)
import os; print(os.path.getsize(A+'portrait_blue.png')//1024,os.path.getsize(A+'portrait_mutant.png')//1024,'KB')
