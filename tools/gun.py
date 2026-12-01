import json,struct,io,math,numpy as np
from PIL import Image,ImageDraw
SRC='/mnt/user-data/uploads/walther_p88_gun.glb'
d=open(SRC,'rb').read(); l=struct.unpack('<I',d[12:16])[0]; j=json.loads(d[20:20+l]); B=d[20+l+8:]
def acc(i):
    a=j['accessors'][i]; bv=j['bufferViews'][a['bufferView']]
    ct={5126:np.float32,5125:np.uint32,5123:np.uint16}[a['componentType']]; nc={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}[a['type']]
    o=bv.get('byteOffset',0)+a.get('byteOffset',0); isz=np.dtype(ct).itemsize*nc; st=bv.get('byteStride',isz)
    raw=np.frombuffer(B,dtype=np.uint8); idx=o+np.arange(a['count'])[:,None]*st+np.arange(isz)[None,:]
    arr=raw[idx].copy().view(ct).reshape(a['count'],nc); return arr if nc>1 else arr[:,0]
p=j['meshes'][0]['primitives'][0]
P=acc(p['attributes']['POSITION']).astype(np.float64); N=acc(p['attributes']['NORMAL']).astype(np.float64); U=acc(p['attributes']['TEXCOORD_0']).astype(np.float64); I=acc(p['indices']).astype(np.uint32)
# file matrix: world=(x, z, -y)
def fm(a): return np.stack([a[:,0],a[:,2],-a[:,1]],1)
P=fm(P); N=fm(N)
# muzzle direction: grip (low y) sits toward the rear
ymin,ymax=P[:,1].min(),P[:,1].max(); low=P[:,1]<ymin+0.3*(ymax-ymin)
cx=(P[:,0].min()+P[:,0].max())/2
muz=+1 if P[low,0].mean()<cx else -1      # muzzle at +X if grip is at -X
print('muzzle sign',muz,'grip x',P[low,0].mean(),'center',cx,'size',P.max(0)-P.min(0))
# rotate so muzzle -> +Z : theta=-90 if muz=+1 else +90
th=math.radians(-90 if muz>0 else 90); c,s=math.cos(th),math.sin(th)
R=np.array([[c,0,s],[0,1,0],[-s,0,c]])
P=P@R.T; N=N@R.T
lenm=P[:,2].max()-P[:,2].min(); S=0.20/lenm
P=P*S
ox=(P[:,0].min()+P[:,0].max())/2; oz=(P[:,2].min()+P[:,2].max())/2; oy=P[:,1].min()+0.55*(P[:,1].max()-P[:,1].min())
P=P-np.array([ox,oy,oz]); print('final bbox',P.min(0),P.max(0))
# texture: diffuse
ext=j['materials'][0]['extensions']['KHR_materials_pbrSpecularGlossiness']; ti=ext['diffuseTexture']['index']; src=j['textures'][ti]['source']
bv=j['bufferViews'][j['images'][src]['bufferView']]
im=Image.open(io.BytesIO(B[bv['byteOffset']:bv['byteOffset']+bv['byteLength']])).convert('RGB'); print('tex',im.size)
if max(im.size)>1024: im=im.resize((1024,1024),Image.LANCZOS)
o=io.BytesIO(); im.save(o,'JPEG',quality=85); jpg=o.getvalue()
blob=bytearray(); views=[]; accs=[]
def add(arr,target=None):
    while len(blob)%4: blob.append(0)
    off=len(blob); b=arr if isinstance(arr,bytes) else arr.tobytes(); blob.extend(b)
    v={"buffer":0,"byteOffset":off,"byteLength":len(b)}
    if target: v["target"]=target
    views.append(v); return len(views)-1
def acc2(bvi,ct,cnt,typ,mn=None,mx=None):
    a={"bufferView":bvi,"componentType":ct,"count":cnt,"type":typ}
    if mn is not None: a["min"]=mn;a["max"]=mx
    accs.append(a); return len(accs)-1
n=len(P)
pa=acc2(add(P.astype(np.float32),34962),5126,n,'VEC3',P.min(0).tolist(),P.max(0).tolist())
na=acc2(add((N/np.maximum(np.linalg.norm(N,axis=1,keepdims=True),1e-9)).astype(np.float32),34962),5126,n,'VEC3')
ua=acc2(add(U.astype(np.float32),34962),5126,n,'VEC2')
ia=acc2(add(I.astype(np.uint32),34963),5125,I.size,'SCALAR')
img=add(jpg)
g={"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"name":"Gun","mesh":0}],
 "meshes":[{"primitives":[{"attributes":{"POSITION":pa,"NORMAL":na,"TEXCOORD_0":ua},"indices":ia,"material":0}]}],
 "materials":[{"name":"gun","pbrMetallicRoughness":{"baseColorTexture":{"index":0},"metallicFactor":0,"roughnessFactor":0.6}}],
 "textures":[{"source":0,"sampler":0}],"images":[{"bufferView":img,"mimeType":"image/jpeg"}],"samplers":[{}],
 "buffers":[{"byteLength":len(blob)}],"bufferViews":views,"accessors":accs}
js=json.dumps(g,separators=(',',':')).encode()
while len(js)%4: js+=b' '
while len(blob)%4: blob.append(0)
glb=b'glTF'+struct.pack('<II',2,12+8+len(js)+8+len(blob))+struct.pack('<I',len(js))+b'JSON'+js+struct.pack('<I',len(blob))+b'BIN\0'+bytes(blob)
open('/home/claude/proj/app/src/main/assets/gun.glb','wb').write(glb); print('glb KB',len(glb)//1024)
# preview: side view from the right (looking along -X), muzzle should point to the right of the image (+Z)
Wd,Hd=500,400; imgp=Image.new('RGB',(Wd,Hd),(30,30,36)); dr=ImageDraw.Draw(imgp)
tr=[]
for t in I.reshape(-1,3):
    a=P[t]; z=a[:,0].mean(); tr.append((z,[(Wd/2+q[2]*1800,Hd/2-q[1]*1800) for q in a]))
tr.sort(key=lambda x:x[0])
for z,pts in tr: dr.polygon(pts,fill=(150,150,160),outline=(60,60,70))
imgp.save('/home/claude/gun_prev.png')
