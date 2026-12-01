import sys; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
from stairs_spec import stairs_items
COL={'conc':(0.42,0.42,0.40),'wall':(0.60,0.56,0.46),'green':(0.12,0.24,0.17),'metal':(0.08,0.08,0.09),'door':(0.30,0.17,0.09),
     'plate':(0.75,0.65,0.2),'lamp':(1,0.85,0.55),'win':(0.10,0.18,0.32),'blood':(0.28,0.01,0.01)}
EM={'lamp':(1.0,0.85,0.55),'win':(0.08,0.14,0.26),'blood':(0.06,0.0,0.0)}
root=N('Stairs'); nodes={}
items=stairs_items()
for key,w,h,d,cx,cy,cz,node in items:
    tgt=root
    if node:
        if node not in nodes: nodes[node]=root.node(node)
        tgt=nodes[node]
    tgt.box((w,h,d),(cx,cy,cz),COL[key],EM.get(key))
print(len(items),'items',write_glb(root,'/home/claude/proj/app/src/main/assets/stairs.glb'))
import os;print(os.path.getsize('/home/claude/proj/app/src/main/assets/stairs.glb')//1024,'KB')
