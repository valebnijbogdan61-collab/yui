import sys, math, random; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
A='/home/claude/proj/app/src/main/assets/'
K='/home/claude/proj/app/src/main/java/com/bohdan/horror/'
random.seed(21)
# ======================= CHASE (вулиця праворуч + лабораторія зовні) =======================
c=N('Chase')
asph=(0.10,0.10,0.11); side=(0.45,0.45,0.47)
c.box((222,0.2,60),(153,-0.1,-14),asph); c.box((222,0.22,5),(153,-0.09,-1.7),side); c.box((222,0.22,4),(153,-0.09,-16),side)
for x in range(48,262,6): c.box((2.5,0.01,0.15),(x,0.02,-9),(0.7,0.7,0.7))
for k in range(4,19):
    x=14*k
    c.cyl(0.07,3.6,(x,1.8,-2.4),(0.12,0.12,0.14)); c.box((0.9,0.07,0.07),(x,3.6,-2.2),(0.12,0.12,0.14)); c.sph(0.18,(x,3.5,-1.9),(1,0.9,0.6),emis=(1.0,0.85,0.5))
for x in range(44,232,16):                      # будинки зліва від дороги (z>0)
    h=random.choice([8,11,14]); c.box((15,h,9),(x+8,h/2,5),(0.30,0.26,0.23))
    for fl in range(int(h//3)):
        for kk in range(4):
            lit=random.random()<0.3
            c.box((1.0,1.3,0.06),(x+2.5+kk*3.4,1.6+3*fl,0.53),(0.9,0.65,0.3) if lit else (0.05,0.07,0.1),emis=(0.7,0.5,0.2) if lit else None)
for x0 in range(44,260,16):                     # далекі будинки
    h=random.choice([9,12,15]); c.box((15,h,10),(x0+8,h/2,-26),(0.09,0.08,0.1))
    for fl in range(int(h//3)):
        for kk in range(4):
            if random.random()<0.3: c.box((1,1.3,0.05),(x0+2.5+kk*3.4,1.6+3*fl,-20.95),(0.9,0.65,0.3),emis=(0.7,0.5,0.2))
ORANGE=(0.9,0.4,0.05); WHITE=(0.9,0.9,0.9)
def fence(root,x):
    root.box((0.15,0.5,16.6),(x,0.75,-8.7),ORANGE)
    for i in range(8): root.box((0.16,0.5,1.0),(x,0.75,-16.2+i*2.2),WHITE)
    for i in range(5): root.box((0.2,1.0,0.2),(x,0.5,-16.8+i*4.1),(0.2,0.2,0.2))
    root.sph(0.14,(x,1.15,-16.5),(1,0.5,0.1),emis=(1,0.4,0.05)); root.sph(0.14,(x,1.15,-0.7),(1,0.5,0.1),emis=(1,0.4,0.05))
FENCES=[70,115,170,215]
fence(c,-31)
for x in FENCES: fence(c,x)
SOL=[]
def crates(x0,x1,z0,z1,h=1.3):
    c.box((x1-x0,h,z1-z0),((x0+x1)/2,h/2,(z0+z1)/2),(0.35,0.22,0.1)); c.box(((x1-x0)*0.7,h*0.8,(z1-z0)*0.7),((x0+x1)/2,h+h*0.4,(z0+z1)/2),(0.40,0.26,0.12))
    SOL.append((x0,z0,x1,z1))
crates(84,88,-12.5,-5.5); crates(186,190,-13,-6)
c.box((4,1.4,4.1),(128,0.7,-2.45),(0.12,0.3,0.15)); c.box((4.2,0.2,4.3),(128,1.5,-2.45),(0.1,0.22,0.12)); SOL.append((126,-4.5,130,-0.4))
c.box((4,1.4,4.1),(202,0.7,-2.45),(0.12,0.3,0.15)); c.box((4.2,0.2,4.3),(202,1.5,-2.45),(0.1,0.22,0.12)); SOL.append((200,-4.5,204,-0.4))
c.box((4.5,0.8,2.2),(146.2,0.7,-9.4),(0.15,0.2,0.3)); c.box((2.4,0.7,2.0),(146.0,1.45,-9.4),(0.08,0.1,0.14))
for sx in (-1.4,1.4):
    for sz in (-0.95,0.95): c.cyl(0.35,0.25,(146.2+sx,0.35,-9.4+sz),(0.03,0.03,0.03),rot=(90,0,0))
SOL.append((144,-10.5,148.5,-8.3))
c.box((30,8,16),(247,4,-9),(0.22,0.22,0.24)); SOL.append((232,-17,262,-1))
c.box((0.3,3.0,3.2),(231.9,1.5,-8),(0.02,0.02,0.03)); c.box((0.25,0.3,5.0),(231.8,3.3,-8),(0.5,0.05,0.05),emis=(0.9,0.05,0.05))
c.box((0.3,3.2,0.3),(231.9,1.6,-9.8),(0.35,0.35,0.38)); c.box((0.3,3.2,0.3),(231.9,1.6,-6.2),(0.35,0.35,0.38))
write_glb(c,A+'chase.glb')
LANES=[(78,94,-3),(120,136,-9),(140,153,-4),(180,196,-3),(196,212,-9)]
kt='package com.bohdan.horror\n\nobject ChaseData {\n    const val LAB_DOOR_X = 232f\n    val fences = floatArrayOf(%s)\n    val solids = arrayOf(\n%s\n    )\n    val lanes = arrayOf(\n%s\n    )\n}\n'%(', '.join('%df'%f for f in FENCES),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff, %.1ff)'%s for s in SOL),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff)'%l for l in LANES))
open(K+'ChaseData.kt','w').write(kt)

# ======================= LAB =======================
CELL=3.0; H=3.2; GW=GH=15
floor=set()
def hl(r,c0,c1):
    for cc in range(min(c0,c1),max(c0,c1)+1): floor.add((cc,r))
def vl(cc,r0,r1):
    for r in range(min(r0,r1),max(r0,r1)+1): floor.add((cc,r))
vl(1,11,13); hl(11,1,12); vl(12,8,11); hl(8,2,12); vl(2,3,8); hl(3,2,7)
for cc in range(8,14):
    for r in range(1,6): floor.add((cc,r))
walls=set()
for (cc,r) in floor:
    for dx in (-1,0,1):
        for dy in (-1,0,1):
            n=(cc+dx,r+dy)
            if n not in floor and 0<=n[0]<GW and 0<=n[1]<GH: walls.add(n)
lab=N('Lab')
def runs(cells):
    out=[]
    for r in range(GH):
        cc=0
        while cc<GW:
            if (cc,r) in cells:
                c0=cc
                while cc<GW and (cc,r) in cells: cc+=1
                out.append((c0,cc,r))
            else: cc+=1
    return out
for c0,c1,r in runs(floor):
    lab.box(((c1-c0)*CELL,0.2,CELL),((c0+c1)/2*CELL,-0.1,(r+0.5)*CELL),(0.17,0.18,0.17))
    lab.box(((c1-c0)*CELL,0.2,CELL),((c0+c1)/2*CELL,H+0.1,(r+0.5)*CELL),(0.2,0.2,0.2))
LS=[]
for c0,c1,r in runs(walls):
    lab.box(((c1-c0)*CELL,H+0.4,CELL),((c0+c1)/2*CELL,H/2-0.1+0.2,(r+0.5)*CELL),(0.29,0.33,0.29))
    LS.append((c0*CELL,r*CELL,c1*CELL,(r+1)*CELL))
route_cells=[(1,13),(1,11),(12,11),(12,8),(2,8),(2,3),(8,3),(12,3)]
route=[((a+0.5)*CELL,(b+0.5)*CELL) for a,b in route_cells]
lamps=[]
for i in range(1,len(route)):
    a=route[i-1]; b=route[i]; n=max(1,int(math.hypot(b[0]-a[0],b[1]-a[1])//6))
    lab.box((0.15,0.15,abs(b[1]-a[1])+0.3) if abs(b[0]-a[0])<0.1 else (abs(b[0]-a[0])+0.3,0.15,0.15),((a[0]+b[0])/2,3.0,(a[1]+b[1])/2),(0.4,0.4,0.42))
    for k in range(n):
        t=(k+0.5)/n; lamps.append((a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t))
for (hx,hz) in [(28.5,7.5),(28.5,13.5),(34.5,7.5),(34.5,13.5),(40.5,7.5),(40.5,13.5),(31.5,10.5)]: lamps.append((hx,hz))
for lx,lz in lamps: lab.box((0.6,0.08,0.3),(lx,H-0.04,lz),(1.0,0.95,0.8),emis=(0.9,0.85,0.7))
CA=(31.5,7.5); CB=(31.5,13.5)
for nm,(cx_,cz_) in (('coilA',CA),('coilB',CB)):
    n_=lab.node(nm,(cx_,0,cz_))
    n_.box((1.3,0.4,1.3),(0,0.2,0),(0.15,0.15,0.17)); n_.cyl(0.32,2.2,(0,1.5,0),(0.5,0.5,0.55)); n_.cyl(0.44,1.5,(0,1.3,0),(0.55,0.32,0.15),n=18)
    n_.sph(0.6,(0,2.75,0),(0.5,0.7,1.0),emis=(0.3,0.5,1.0),sy=0.65)
BTN=(36.5,17.8)
lab.box((0.6,0.8,0.12),(BTN[0],1.3,17.93),(0.08,0.08,0.09)); lab.cyl(0.13,0.1,(BTN[0],1.3,17.82),(0.9,0.05,0.05),emis=(0.9,0.05,0.05),rot=(90,0,0))
lab.box((1.7,0.8,0.8),(27,0.4,4.0),(0.30,0.22,0.12)); lab.box((1.8,0.06,0.9),(27,0.83,4.0),(0.35,0.35,0.37))
for (bx_,bz_,w_) in [(40,4.5,1.2),(40,6,0.9),(25.6,16.5,1.2),(26,15.4,0.8),(33,16.8,1.4)]: lab.box((w_,w_,w_),(bx_,w_/2,bz_),(0.35,0.25,0.12))
cv=lab.node('cave')
import random as _r
_r.seed(5)
for i in range(16): cv.box((_r.uniform(0.8,1.6),_r.uniform(1.0,3.2),_r.uniform(0.8,1.6)),(_r.uniform(18.4,20.6),_r.uniform(0.5,2.6),_r.uniform(9.4,11.6)),(0.3,0.3,0.28))
cv.box((3.0,3.2,3.0),(19.5,1.6,10.5),(0.26,0.26,0.25))
write_glb(lab,A+'lab.glb')
spawn=route[0]
kt='package com.bohdan.horror\n\nobject LabData {\n    const val SPAWN_X = %.2ff\n    const val SPAWN_Z = %.2ff\n    const val COIL_AX = %.2ff\n    const val COIL_AZ = %.2ff\n    const val COIL_BX = %.2ff\n    const val COIL_BZ = %.2ff\n    const val STOP_X = 31.5f\n    const val BTN_X = %.2ff\n    const val BTN_Z = %.2ff\n    const val SYR_X = 27f\n    const val SYR_Z = 4.0f\n    val route = arrayOf(\n%s\n    )\n    val lamps = arrayOf(\n%s\n    )\n    val solids = arrayOf(\n%s\n    )\n}\n'%(spawn[0],spawn[1]+0.0,CA[0],CA[1],CB[0],CB[1],BTN[0],BTN[1],',\n'.join('        floatArrayOf(%.2ff, %.2ff)'%p for p in route),',\n'.join('        floatArrayOf(%.2ff, %.2ff)'%p for p in lamps),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff, %.1ff)'%s for s in LS))
open(K+'LabData.kt','w').write(kt)

# ======================= дрібні моделі =======================
sy=N('Syringe')       # см -> м, вздовж +Z
def sb(w,h,d,x,y,z,col,em=None,rot=(0,0,0)): sy.box((w/100,h/100,d/100),(x/100,y/100,z/100),col,em)
sy.cyl(0.011,0.10,(0,0,0.0),(0.6,0.75,1.0),emis=(0.1,0.25,0.6),rot=(90,0,0))
sy.cyl(0.0085,0.075,(0,0,0.012),(0.1,0.45,1.0),emis=(0.1,0.4,1.0),rot=(90,0,0))
sy.cyl(0.004,0.07,(0,0,-0.07),(0.9,0.9,0.9),rot=(90,0,0)); sb(2.4,2.4,0.4,0,0,-10.6,(0.9,0.9,0.9)); sb(3.2,0.5,0.8,0,0,5.2,(0.9,0.9,0.9)); sb(0.5,3.2,0.8,0,0,5.2,(0.9,0.9,0.9))
sy.cyl(0.0035,0.012,(0,0,0.056),(0.7,0.7,0.75),rot=(90,0,0)); sy.cyl(0.0012,0.04,(0,0,0.082),(0.8,0.8,0.85),rot=(90,0,0))
write_glb(sy,A+'syringe.glb')
bo=N('Bolt'); bo.box((0.05,0.05,1.0),(0,0,0.5),(0.7,0.85,1.0),emis=(0.7,0.9,1.0)); write_glb(bo,A+'bolt.glb')
gi=N('Gib'); gi.box((0.3,0.2,0.25),(0,0,0),(1,1,1)); gi.box((0.12,0.12,0.3),(0.1,0.08,0.05),(0.85,0.85,0.85)); write_glb(gi,A+'gibs.glb')
import os
for f in ('chase','lab','syringe','bolt','gibs'): print(f, os.path.getsize(A+f+'.glb')//1024,'KB')
print(len(floor),'floor cells', len(LS),'wall runs', len(lamps),'lamps', len(SOL),'chase solids')
