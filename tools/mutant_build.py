import sys, math; sys.path.insert(0,'/home/claude/proj/tools')
import numpy as np
from glbkit import *
A='/home/claude/proj/app/src/main/assets/'
SKIN=(0.24,0.12,0.11); MUSC=(0.40,0.06,0.07); BONE=(0.86,0.82,0.68); DARK=(0.07,0.06,0.06); TEETH=(0.92,0.9,0.8); MOUTH=(0.14,0.0,0.01)
RED=(1.0,0.08,0.04); VEIN=(0.8,0.04,0.04)
def tube(node,p0,p1,r0,r1,col,emis=None,n=10):
    p0=np.array(p0,float); p1=np.array(p1,float); a=p1-p0; L=np.linalg.norm(a)
    if L<1e-6: return
    a=a/L; t=np.array([1,0,0]) if abs(a[0])<0.9 else np.array([0,1,0])
    u=np.cross(a,t); u/=np.linalg.norm(u); v=np.cross(a,u)
    V=[];Ns=[];F=[]
    for i in range(n):
        for j in (i,i+1):
            th=2*math.pi*j/n; d=u*math.cos(th)+v*math.sin(th)
            V.append(p0+d*r0); Ns.append(d)
            V.append(p1+d*r1); Ns.append(d)
    for i in range(n):
        b=i*4; F+=[(b,b+1,b+3),(b,b+3,b+2)]
    b=len(V); V.append(p0); Ns.append(-a); V.append(p1); Ns.append(a)
    for i in range(n):
        th0=2*math.pi*i/n; th1=2*math.pi*(i+1)/n
        c0=u*math.cos(th0)+v*math.sin(th0); c1=u*math.cos(th1)+v*math.sin(th1)
        k=len(V); V+= [p0+c0*r0, p0+c1*r0, p1+c0*r1, p1+c1*r1]; Ns+=[-a,-a,a,a]
        F+=[(b,k,k+1),(b+1,k+2,k+3)]
    node._g2(V,Ns,F,col,emis,(0,0,0),(0,0,0))
def ell(node,c,r,col,sc=(1,1,1),emis=None,la=9,lo=14):
    V=[];Ns=[];F=[]
    for i in range(la+1):
        th=math.pi*i/la
        for k in range(lo+1):
            ph=2*math.pi*k/lo; x,y,z=math.sin(th)*math.cos(ph),math.cos(th),math.sin(th)*math.sin(ph)
            V.append((c[0]+r*sc[0]*x,c[1]+r*sc[1]*y,c[2]+r*sc[2]*z))
            nn=np.array([x/sc[0],y/sc[1],z/sc[2]]); Ns.append(nn/np.linalg.norm(nn))
    for i in range(la):
        for k in range(lo):
            a=i*(lo+1)+k; b=a+lo+1; F+=[(a,b,a+1),(a+1,b,b+1)]
    node._g2(V,Ns,F,col,emis,(0,0,0),(0,0,0))
root=N('Mutant'); body=root.node('body'); s1=root.node('spk1'); s2=root.node('spk2'); s3=root.node('spk3')
# --- торс, таз, шия
ell(body,(0,1.5,-0.05),0.5,SKIN,(1.1,0.8,0.9)); ell(body,(0,1.95,0.0),0.55,SKIN,(1.0,1.0,0.85))
ell(body,(0,1.9,0.36),0.3,MUSC,(0.8,1.0,0.35)); ell(body,(0,2.55,0.15),0.85,SKIN,(1.15,0.9,0.95)); ell(body,(0,2.5,0.62),0.45,MUSC,(0.9,1.0,0.4),emis=(0.15,0.0,0.0))
for i in range(5):
    y=2.2+i*0.14
    for s in (-1,1):
        tube(body,(s*0.12,y,0.6),(s*0.55,y+0.05,0.72),0.045,0.04,BONE); tube(body,(s*0.55,y+0.05,0.72),(s*0.85,y-0.1,0.45),0.04,0.025,BONE)
tube(body,(0,2.95,0.25),(0,3.05,0.6),0.3,0.22,SKIN)
# --- голова
ell(body,(0,3.1,0.78),0.38,(0.36,0.26,0.22),(0.95,1.1,1.1)); ell(body,(0,2.85,1.02),0.22,MOUTH,(0.8,0.6,0.9))
tube(body,(0,2.85,0.8),(0,2.6,1.32),0.22,0.12,SKIN)
for i in range(9):
    x=-0.2+i*0.05
    tube(body,(x,2.98,1.02),(x,2.76,1.08),0.018,0.0,TEETH,n=6); tube(body,(x,2.68,1.2),(x,2.9,1.18),0.018,0.0,TEETH,n=6)
for s in (-1,1): ell(body,(s*0.2,3.2,1.12),0.075,RED,emis=(1.0,0.1,0.05))
ell(body,(0,3.36,1.05),0.05,RED,emis=(1.0,0.1,0.05))
# --- руки
for s in (-1,1):
    ell(body,(s*1.0,2.65,0.1),0.45,SKIN); tube(body,(s*1.0,2.6,0.1),(s*1.35,1.85,0.4),0.3,0.22,SKIN); ell(body,(s*1.35,1.85,0.4),0.22,SKIN)
    tube(body,(s*1.35,1.85,0.4),(s*1.45,0.85,0.8),0.24,0.15,MUSC); ell(body,(s*1.45,0.8,0.85),0.17,SKIN,(1,1,1.2))
    for j in range(4):
        xo=(j-1.5)*0.07; tube(body,(s*1.45+xo,0.8,0.92),(s*1.5+xo*1.8,0.22,1.6),0.05,0.004,DARK,n=7)
    tube(body,(s*1.38,0.82,0.95),(s*1.2,0.35,1.5),0.045,0.004,DARK,n=7)
    tube(body,(s*0.55,2.2,0.6),(s*0.75,1.75,1.0),0.11,0.08,SKIN); tube(body,(s*0.75,1.75,1.0),(s*0.7,1.45,1.25),0.08,0.05,SKIN)
    for j in range(3): tube(body,(s*0.7+(j-1)*0.04,1.45,1.25),(s*0.72+(j-1)*0.08,1.15,1.5),0.03,0.003,DARK,n=6)
# --- ноги
for s in (-1,1):
    ell(body,(s*0.5,1.5,0),0.38,SKIN); tube(body,(s*0.5,1.5,0),(s*0.6,0.95,0.4),0.3,0.22,SKIN); ell(body,(s*0.6,0.95,0.4),0.2,SKIN)
    tube(body,(s*0.6,0.95,0.4),(s*0.6,0.28,-0.05),0.2,0.1,MUSC); tube(body,(s*0.6,0.28,-0.05),(s*0.62,0.06,0.45),0.12,0.07,SKIN)
    for j in range(3): tube(body,(s*0.62+(j-1)*0.07,0.06,0.45),(s*0.64+(j-1)*0.1,0.02,0.85),0.04,0.003,DARK,n=6)
# --- вени
for i in range(12):
    a=i*0.52; y=1.6+0.1*i
    tube(body,(0.5*math.sin(a),y,0.55*math.cos(a)+0.1),(0.5*math.sin(a+0.5),y+0.22,0.55*math.cos(a+0.5)+0.1),0.018,0.012,VEIN,emis=(0.8,0.04,0.04),n=5)
# --- шипи: група 1 (хребет), 2 (плечі, коліна, лікті), 3 (роги, леза, щелепа)
for i in range(9):
    y=1.7+i*0.16; z=-0.45-0.02*i; L=0.35+0.03*i
    tube(s1,(0,y,z),(0,y+0.12,z-L),0.07,0.0,BONE,n=8)
for s in (-1,1):
    for k in range(3):
        tube(s2,(s*1.0,2.85,0.1+(k-1)*0.12),(s*(1.15+0.28*k),3.45+0.12*(1-k),0.0+(k-1)*0.25),0.09,0.0,BONE,n=8)
    tube(s2,(s*0.6,0.95,0.55),(s*0.62,1.0,1.15),0.08,0.0,BONE,n=8); tube(s2,(s*1.35,1.85,0.05),(s*1.58,1.9,-0.55),0.09,0.0,BONE,n=8)
    tube(s2,(s*0.5,1.6,-0.35),(s*0.75,1.5,-0.8),0.08,0.0,BONE,n=8)
    tube(s3,(s*0.25,3.4,0.6),(s*0.55,4.05,0.15),0.07,0.0,BONE,n=8); tube(s3,(s*0.3,3.35,0.7),(s*0.8,3.75,0.85),0.06,0.0,BONE,n=8)
    tube(s3,(s*0.2,2.7,1.22),(s*0.42,2.4,1.55),0.05,0.0,BONE,n=8); tube(s3,(s*1.4,1.5,0.7),(s*1.78,0.9,0.4),0.07,0.0,BONE,n=8)
    tube(s3,(s*0.42,3.0,0.55),(s*0.9,3.2,0.1),0.05,0.0,BONE,n=8)
import os
print(write_glb(root,A+'mutant.glb'),os.path.getsize(A+'mutant.glb')//1024,'KB')
# превʼю: спереду і збоку
import preview
w=preview.load('mutant.glb')
preview.render([w],np.array([0,2.0,6.5]),math.pi,0.0,'/home/claude/mut_front.png',W=360,H=520,fov=60)
preview.render([w],np.array([6.5,2.0,0.5]),-math.pi/2,0.0,'/home/claude/mut_side.png',W=360,H=520,fov=60)
