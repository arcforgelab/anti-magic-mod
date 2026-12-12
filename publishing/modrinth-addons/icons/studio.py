# Anti Magick • 14 original hard-surface voxel models for Blender 4.5
# Use a fresh Blender background process as described in README.md.
import bpy, math, sys, os, argparse, random
from math import sin, cos, pi, atan2, radians, hypot
from mathutils import Vector
from pathlib import Path
from functools import lru_cache

args=argparse.ArgumentParser()
args.add_argument('--out',default='renders')
args.add_argument('--size',type=int,default=512)
args.add_argument('--samples',type=int,default=32)
args.add_argument('--save',default='')
args.add_argument('--models',default='all')
args.add_argument('--device',default='AUTO')
args.add_argument('--no-render',action='store_true')
args.add_argument('--view',default='hero',choices=['hero','front','detail'])
args.add_argument('--glow',type=float,default=0.16)
cfg=args.parse_args(sys.argv[sys.argv.index('--')+1:] if '--' in sys.argv else [])
OUT=Path(cfg.out).resolve()
OUT.mkdir(exist_ok=True,parents=True)
bpy.ops.wm.read_factory_settings(use_empty=True)
def gpu():
    if cfg.device=='CPU':return False
    prefs=bpy.context.preferences.addons['cycles'].preferences
    for kind in (['OPTIX','CUDA','HIP','METAL'] if cfg.device=='AUTO' else [cfg.device]):
        try:
            prefs.compute_device_type=kind
            prefs.refresh_devices()
            found=False
            for dev in prefs.devices:
                dev.use=dev.type==kind
                if dev.use:
                    found=True
                    print('Rendering with',kind,dev.name,flush=True)
            if found:return True
        except: pass
    return False
GPU=gpu()
def lin(h):
    if isinstance(h,tuple):return h
    h=h.lstrip('#')
    return tuple(((v+0.055)/1.055)**2.4 if v>0.04045 else v/12.92 for v in [int(h[i:i+2],16)/255 for i in (0,2,4)])
def rgba(h):
    return (*lin(h),1.)
def color_s(h,amt):
    return tuple(x*amt for x in lin(h))

@lru_cache(None)
def material(name,hexcolor,metal=.38,rough=.33,emit=0.,grain=0.,freq=1.6):
    m=bpy.data.materials.new(name)
    m.diffuse_color=rgba(hexcolor)
    m.use_nodes=True
    nd=m.node_tree.nodes
    connect=m.node_tree.links.new
    shader=nd.get('Principled BSDF')
    shader.inputs['Base Color'].default_value=rgba(hexcolor)
    shader.inputs['Metallic'].default_value=metal
    shader.inputs['Roughness'].default_value=rough
    if emit:
        shader.inputs['Emission Color'].default_value=rgba(hexcolor)
        shader.inputs['Emission Strength'].default_value=emit
    if grain:
        def vop(key,x):
            n=nd.new('ShaderNodeVectorMath')
            n.operation=key;n.location=(x,270)
            return n
        geo=nd.new('ShaderNodeNewGeometry');geo.location=(-1340,270)
        a=vop('SCALE',-1150);a.inputs['Scale'].default_value=freq
        b=vop('FLOOR',-950)
        noise=nd.new('ShaderNodeTexWhiteNoise');noise.noise_dimensions='3D';noise.location=(-745,270)
        f=nd.new('ShaderNodeMath');f.operation='MULTIPLY_ADD';f.location=(-545,270)
        f.inputs[1].default_value=grain*2
        f.inputs[2].default_value=1-grain
        c=vop('SCALE',-340);c.inputs[0].default_value=lin(hexcolor)
        connect(geo.outputs['Position'],a.inputs[0]);connect(a.outputs[0],b.inputs[0])
        connect(b.outputs[0],noise.inputs[0]);connect(noise.outputs['Value'],f.inputs[0])
        connect(f.outputs[0],c.inputs['Scale']);connect(c.outputs[0],shader.inputs['Base Color'])
        if emit:connect(c.outputs[0],shader.inputs['Emission Color'])
    return m

void=material('Obsidian • socket','10111a',.26,.41,0,.18)
black=material('Carbon • gaskets','1c1c26',.48,.39,0,.31)
iron=material('Graphite • plates','363946',.58,.36,0,.30)
zinc=material('Blue steel • rails','575b6b',.64,.33,0,.32)
edge=material('Cut steel • highlights','858895',.68,.29,0,.22)
bright=material('Polished silver','bfc7d6',.72,.24,0,.15)
cu0=material('Burnished copper • recess','74351f',.50,.38,0,.34)
cu=material('Worked copper • casing','cc6d42',.58,.33,0,.34)
cu1=material('Bright copper • lips','f49864',.57,.32,0,.22)
gold=material('Dwarven gold','f6a339',.56,.29,.12,.17)
goldHi=material('Dwarven gold • light','ffda75',.40,.29,.22,.11)
goldDeep=material('Dwarven gold • dark','99441c',.48,.33,0,.23)
bone=material('Porcelain • warm','ffeed2',.17,.33,.10,.14)
white=material('Porcelain • white','dfeeff',.21,.31,.16,.12)
def matte(h):return material('Enamel • '+h,h,.22,.36,.065,.19)
def fire(h,p=1.0):return material('Light • '+h+' %.2f'%p,h,.14,.29,p,.10)

def group(name):
    global col
    col=bpy.data.collections.new(name)
    sc.collection.children.link(col)
def place(name,data,xyz,rot=(0,0,0),b=.0):
    ob=bpy.data.objects.new(name,data)
    col.objects.link(ob)
    ob.location=xyz;ob.rotation_euler=rot
    if b>.0001:
        be=ob.modifiers.new('Machined edge','BEVEL')
        be.width=b;be.segments=2 if b>=.075 else 1;be.limit_method='ANGLE';be.angle_limit=.25
        be.harden_normals=True
        be.use_clamp_overlap=True
        wn=ob.modifiers.new('Weighted normals','WEIGHTED_NORMAL');wn.keep_sharp=True
    return ob
@lru_cache(None)
def mesh(name,verts,faces,mats,indices=()):
    m=bpy.data.meshes.new(name)
    m.from_pydata(verts,[],faces)
    for ma in mats:m.materials.append(ma)
    if indices:
        for poly,j in zip(m.polygons,indices): poly.material_index=j
    m.update()
    return m
@lru_cache(None)
def cubedata(w,l,h,m):
    v=tuple((x*w*.5,y*l*.5,z*h*.5) for x,y,z in
        ((-1,-1,-1),(1,-1,-1),(1,1,-1),(-1,1,-1),(-1,-1,1),(1,-1,1),(1,1,1),(-1,1,1)))
    faces=((0,3,2,1),(4,5,6,7),(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7))
    return mesh('Voxel',v,faces,(m,))
def box(x,y,z,w,l,h,m,b=.045,r=(0,0,0),n='Plate'):
    return place(n,cubedata(w,l,h,m),(x,y,z),r,min(b,min(w,l,h)*.42))
# Local front plane uses horizontal X, vertical Z and depth D measured toward the viewer.
def panel(x,z,w,h,d,t,m,b=.045,ang=0,n='Relief'):
    return box(x,-d+t*.5,z,w,t,h,m,b,(0,-ang,0),n)
def bar(a,c,w,d,t,m,b=.035,n='Fillet'):
    x1,z1=a;x2,z2=c
    return panel((x1+x2)/2,(z1+z2)/2,hypot(x2-x1,z2-z1),w,d,t,m,b,atan2(z2-z1,x2-x1),n)
def rect(w,h,cut):
    a=w*.5;e=h*.5;c=min(cut,a-.001,e-.001)
    return ((-a+c,-e),(a-c,-e),(a,-e+c),(a,e-c),(a-c,e),(-a+c,e),(-a,e-c),(-a,-e+c))
def shape(points,d,t,m,b=.045,x=0,z=0,n='Casting'):
    p=list(points);L=len(p)
    if sum(u[0]*v[1]-v[0]*u[1] for u,v in zip(p,p[1:]+p[:1]))<0:p.reverse()
    v=tuple((a,u,h) for u in (-t/2,t/2) for a,h in p)
    f=(tuple(range(L)),tuple(range(2*L-1,L-1,-1)))+tuple((i,i+L,(i+1)%L+L,(i+1)%L) for i in range(L))
    return place(n,mesh(n,v,f,(m,)),(x,-d+t/2,z),b=b)
def octo(x,z,w,h,c,d,t,m,b=.055,n='Socket'):
    return shape(rect(w,h,c),d,t,m,b,x,z,n)
def band(x,z,w,h,c,r,d,t,m,b=.045,n='Surround'):
    outer=rect(w,h,c)
    inner=rect(w-r*2,h-r*2,max(.05,c-.58*r))
    v=tuple((a,u,hg) for u in (-t/2,t/2) for a,hg in outer+inner)
    faces=[]
    for i in range(8):
        j=(i+1)%8
        faces.extend([(i,j,j+8,i+8),(16+i,24+i,24+j,16+j),(i,i+16,j+16,j),(8+i,8+j,24+j,24+i)])
    return place(n,mesh(n,v,tuple(faces),(m,)),(x,-d+t/2,z),b=b)
def polyline(p,width,d,t,m,b=.035):
    for a,c in zip(p,p[1:]):bar(a,c,width,d,t,m,b)
def small_star(x,z,s,d,m):
    panel(x,z,s*.34,s,d,.26,m,.03)
    panel(x,z,s,s*.34,d+.012,.25,m,.03)
def diamond(x,z,w,h,d,m,t=.38,b=.05):
    return shape([(-w/2,0),(0,h/2),(w/2,0),(0,-h/2)],d,t,m,b,x,z,'Diamond')
def gem(x,z,w,h,d,dep,pal,n='Cut crystal'):
    # Three tiers and a small offset table give the gemstone a readable asymmetric highlight.
    pts=[(0,-1),(.72,-.34),(1,0),(.72,.34),(0,1),(-.72,.34),(-1,0),(-.72,-.34)]
    v=tuple((a*w/2*scale+ox,dy,k*h/2*scale+oz) for scale,ox,oz,dy in [(1,0,0,0),(.89,0,0,-.29*dep),(.40,-.03*w,.022*h,-dep)] for a,k in pts)
    faces=[];indices=[]
    for i in range(8):
        j=(i+1)%8
        faces.extend(((8+i,i,j,8+j),(16+i,8+i,8+j,16+j)))
        indices.extend(([0,1,1,2,2,1,0,0][i],[1,1,2,3,4,3,2,1][i]))
    faces.extend((tuple(range(16,24)),tuple(range(7,-1,-1))))
    indices.extend((3,0))
    return place(n,mesh(n,v,tuple(faces),tuple(pal),tuple(indices)),(x,-d,z),b=.018)
def aim(ob,p):
    ob.rotation_euler=(Vector(p)-ob.location).to_track_quat('-Z','Y').to_euler()
def lamp(name,typ,p,h,power,size,target=(0,0,0),height=0):
    l=bpy.data.lights.new(name,typ)
    l.energy=power;l.color=lin(h)
    if typ=='AREA':
        l.shape='RECTANGLE';l.size=size;l.size_y=height or size
    else:l.shadow_soft_size=size
    o=place(name,l,p)
    if typ=='AREA':aim(o,target)
    return o


# signature parts: an induction socket, four forged brackets, vents and a front module.
def shell(k):
    group('01  •  Housing')
    box(0,0,0,15.25,12.95,15.25,black,.28,n='Insulator')
    box(0,0,0,15.61,12.32,15.60,iron,.24,n='Block')
    box(0,-6.32,0,15.52,.68,15.52,black,.18,n='Front gasket')
    for s in [-1,1]:
        box(0,6.12*s,0,15.84,1.10,15.87,iron,.19,n='Shock frame')
        box(0,5.08*s,0,15.96,.52,15.96,black,.065,n='Separator')
        box(0,4.78*s,0,15.97,.23,15.97,zinc,.06,n='Chamfer')
    for s in [-1,1]:
        box(s*7.68,0,0,.62,9.12,12.6,black,.10,n='Cooling recess')
        box(s*7.91,0,0,.36,8.35,11.50,zinc,.11,n='Vent casing')
        box(s*8.01,0,0,.35,7.56,10.48,void,.08,n='Vent cutout')
        for side in [-1,1]:
            box(s*7.94,side*4.17,0,.37,.45,10.72,cu0,.05,n='Bus')
            box(s*7.96,side*4.16,0,.40,.48,6.45,cu,.05,n='Bus')
            box(s*7.90,0,side*6.86,.42,8.62,1.12,iron,.09,n='Side strake')
        for j in range(3):
            y=(j-1)*2.22
            length=5.8 if j==1 else 4.1
            box(s*8.20,y,.35,.30,1.02,8.23,black,.095,n='Casing')
            box(s*8.27,y,.35,.22,.72,length+.7,glow0,.035,n='Tube')
            box(s*8.34,y,.35,.17,.48,length,glow,.035,n='Cooling light')
            for sign in (-1,1):
                box(s*8.3,y,sign*(length/2+.63)+.35,.49,1.02,1.13,iron,.065,n='Grille end')
        for j in [-1,1]:
            box(s*8.26,1.11*j,0,.64,.65,9.35,zinc,.075,n='Cooling fin')
            box(s*8.26,1.11*j,-.4,.70,.67,3.8,iron,.055,n='Cooling fin')
        for sign in (-1,1):
            box(s*8.11,sign*3.48,0,.67,.5,8.95,iron,.065,n='Vent jamb')
        # Backplate
        box(s*4.65,6.50,0,2.1,.42,10.1,zinc,.12,n='Backplate')
    box(0,6.54,0,6.65,.42,9.74,void,.15,n='Service panel')
    for n in range(5):box(0,6.87,2.7-n*1.35,5.23,.54,.67,iron,.08,n='Service grille')
    box(0,0,-7.76,11.8,8.6,.45,black,.1,n='Foot')
    group('02  •  Copper corner clamps')
    for x in [-1,1]:
      for z in [-1,1]:
        box(x*6.86,0,z*6.86,2.36,9.32,2.36,iron,.13,n='Runner')
        for y in [-1,1]:
            def corner(xx,yy,zz,w,l,h,m,b=.09,n='Clamp'):
                return box(x*xx,y*yy,z*zz,w,l,h,m,b,n=n)
            corner(6.76,5.58,6.76,3.00,2.78,3.00,cu0,.19,'Copper support')
            corner(6.83,5.72,6.83,2.86,2.83,2.86,cu,.16,'Copper cap')
            corner(6.78,6.04,6.78,3.15,2.40,3.15,cu,.145)
            corner(6.86,4.77,6.86,2.85,.30,2.85,cu1,.06,'Edge catch')
            # Pair of small lips over the steel rails
            corner(5.56,6.15,7.55,1.73,2.09,1.49,cu,.085)
            corner(7.55,6.15,5.56,1.49,2.09,1.73,cu,.085)
            corner(6.88,7.245,6.88,1.20,.17,1.20,cu0,.05,'Bolt well')
            corner(6.88,7.37,6.88,.75,.22,.75,black,.07,'Bolt')
            corner(6.88,7.49,6.88,.48,.13,.48,zinc,.035,'Rivet')
            corner(6.88,6.1,8.36,.94,.94,.16,cu0,.045)
            corner(6.88,6.1,8.45,.56,.56,.14,zinc,.045)
            corner(8.35,6.14,6.88,.16,.85,.85,cu0,.04)
            corner(8.46,6.14,6.88,.14,.56,.56,iron,.03)
    group('03  •  Top induction plate')
    box(0,0,7.82,11.15,9.16,.52,black,.12,n='Lid')
    box(0,0,8.035,9.53,8.1,.35,zinc,.09,n='Lid trim')
    box(0,0,8.208,8.83,7.43,.22,void,.07,n='Induction channel')
    box(0,0,8.28,7.44,6.36,.38,cu,.095,n='Copper induction coil')
    box(0,0,8.43,6.61,5.53,.24,black,.08,n='Coil insulator')
    box(0,0,8.49,4.60,3.94,.37,zinc,.11,n='Socket')
    box(0,0,8.64,3.56,2.91,.22,void,.055,n='Well')
    box(0,0,8.74,2.64,2.11,.16,glow,.08,n='Status lamp')
    for sign in [-1,1]:
        box(0,sign*5.96,7.96,9.08,.83,.44,zinc,.06,n='Ridge')
        box(sign*6.6,0,8.02,1.41,7.57,.35,black,.06,n='Top cooling')
        for j in range(-2,3):
            box(sign*6.6,j*1.37,8.19,1.39,.81,.39,zinc if j!=0 else cu,.06,n='Top vent')
    group('04  •  Front bezel')
    for s in [-1,1]:
        for ang in [0,pi/2]:
            x,z=(0,s*7.12) if not ang else (s*7.12,0)
            panel(x,z,9.55,1.45,7.05,.87,iron,.145,ang,'Bezel')
            panel(x,z,8.60,.78,7.22,.47,zinc,.09,ang,'Face rail')
            panel(x,z,5.48,.57,7.35,.36,black,.06,ang,'Face rail')
            panel(x,z,3.37,.23,7.39,.21,cu if not ang else glow,.036,ang,'Inlay')
    # A deep chamfered well makes the central form cast its own shadow.
    cut = 2.85 if k in ['core','etherology','ars-nouveau','deeper-and-darker','the-twilight-forest','neoorigins','bonfires'] else 1.12
    octo(0,0,13.3,13.3,cut+.24,6.91,.50,black,.085)
    band(0,0,13.15,13.15,cut,.78,7.54,.70,zinc,.09)
    band(0,0,12.21,12.21,cut-.26,.43,7.65,.70,iron,.08)
    band(0,0,11.32,11.32,max(.36,cut-.6),.24,7.16,.34,glow0,.048)
    octo(0,0,11.11,11.11,max(.30,cut-.72),6.99,.23,face,.02)
    if cut>2:
        for i in [-1,1]:
            for j in [-1,1]:
                panel(i*4.83,j*4.83,1.66,.85,7.69,.55,black,.06,-i*j*pi/4,'Diagonal clasp')
                panel(i*4.83,j*4.83,1.13,.53,7.81,.46,cu,.055,-i*j*pi/4,'Diagonal clasp')
    for s in [-1,1]:
        for t in [-1,1]:
            panel(6.99*s,3.97*t,.70,.74,7.36,.33,black,.045,n='Corner seam')
            panel(6.99*s,3.97*t,.37,.39,7.45,.18,edge,.035,n='Rivet')


def core():
    for i in range(4):
        a=i*pi/2
        rot=lambda u,v:(u*cos(a)-v*sin(a),u*sin(a)+v*cos(a))
        for sign in [-1,1]:
            x,z=rot(sign*1.72,3.98)
            panel(x,z,1.43,.95,7.71,.76,cu,.075,a)
            x,z=rot(sign*2.08,3.46)
            panel(x,z,.77,.53,7.83,.77,cu1,.06,a)
        x,z=rot(0,4.27)
        panel(x,z,2.38,1.67,7.46,.63,zinc,.085,a)
        panel(x,z,1.50,1.64,7.74,.87,iron,.06,a)
        panel(x,z,.83,1.27,7.98,.45,glow,.04,a)
    iso_cube(.64,.47,3.88,8.85)
    for i,j in [(-1,1),(1,-1)]:
        small_star(i*3.35,j*2.95,1.03,7.83,flash)
    for i,j in [(1,1),(-1,-1)]:diamond(i*3.45,j*3.02,.52,.52,7.67,glow)

def iso_cube(x,z,s,d):
    from mathutils import Euler
    ang=(radians(14),radians(-6),radians(-21))
    mat=Euler(ang).to_matrix()
    def c(loc,dims,m,b):
        q=Vector((x,-d,z))+mat@Vector(loc)
        return box(*q,*dims,m,b,ang,'Crystal')
    c((0,0,0),(s,s,s),fire('6910ec',.69),.145)
    for axis,sgn in [(0,1),(1,-1),(2,1)]:
        for j,scale in enumerate([.88,.59,.30]):
            m=[[fire('4608b7',.38),fire('650cce',.40),fire('9624ff',.68)],
               [fire('8014ed',.91),fire('ad3aff',1.2),fire('eaa2ff',2.2)],
               [fire('bd72ff',1.24),fire('d897ff',1.8),fire('f9deff',1.92)]][axis][j]
            delta=[0,0,0];delta[axis]=sgn*(s*.50+.062*j)
            sizes=[s*scale]*3;sizes[axis]=.115
            c(delta,sizes,m,.036)
def cc_tweaked():
    octo(0,.35,10.58,8.27,.68,7.96,1.05,matte('aac5c5'),.13,n='Ceramic shell')
    octo(0,.35,9.42,7.10,.50,8.13,.53,black,.095,n='CRT bezel')
    octo(0,.38,8.85,6.51,.37,8.16,.43,matte('063933'),.07,n='CRT')
    for j in range(9):panel(0,.37+.69*(j-4),8.37,.11,8.23,.12,matte('06504a'),.016,n='Scanline')
    for j in range(-2,3):
        panel(-1.37-.90*abs(j),.64+.90*j,1.04,1.04,8.68,.56,flash if abs(j)<2 else pop,.045,n='Prompt')
    panel(1.70,-1.13,3.19,.93,8.71,.56,glow,.06,n='Caret')
    panel(0,-3.88,4.18,1.20,7.63,.65,zinc,.08,n='Foot')
    panel(0,-4.43,6.13,.71,8.11,1.1,edge,.09,n='Foot')
    panel(3.76,-3.42,.65,.32,8.08,.23,glow,.025,n='Power')
def irons_spells():
    # Hardbound grimoire: book block, fanned pages and red leather binding.
    leather=matte('a21620');scarlet=fire('ff3919',.48)
    for s in [-1,1]:
        def page(x1,x2,top,bottom,rise,d,m):
            pts=[(x1*s,top),(x2*s,top+rise),(x2*s,bottom+rise),(x1*s,bottom)]
            shape(pts,d,.54,m,.048,n='Open book')
        page(.06,5.06,2.38,-4.06,1.01,7.76,leather)
        page(.04,4.96,2.36,-3.77,1.01,7.98,scarlet)
        page(.11,4.55,2.5,-3.21,.91,8.17,gold)
        page(.12,4.27,2.54,-2.83,.95,8.38,bone)
        for j in range(3):
            start=.86
            end=3.48 if j!=2 else 2.64
            bar((s*start,.79-j*1.03),(s*end,.79-j*1.03+(end-start)*.22),.34,8.53,.21,cu0,.03)
        panel(s*4.68,-2.63,.67,.95,8.26,.57,goldHi,.07)
    panel(0,-.55,.59,6.36,8.52,.47,goldDeep,.04,n='Spine')
    panel(0,-3.68,1.39,1.45,8.51,.64,scarlet,.05,n='Binding')
    diamond(.15,2.71,3.50,4.83,8.66,gold,.51,.08)
    gem(.18,2.75,2.65,3.84,8.69,.75,(leather,fire('cb1306',.4),glow,pop,flash))
    small_star(-2.51,3.98,1.16,7.66,flash);small_star(2.59,3.95,.93,7.83,glow)


def origins():
    # Long bifurcated vanes on a bright quill, with a second layer of rose enamel.
    spine=matte('7b2257')
    bar((-3.9,-4.24),(4.15,4.24),.83,7.88,.77,spine,.085)
    # Pixel stairs keep a broad silhouette and a small notch in the trailing edge.
    points=[(-3.78,-2.62),(-3.78,.44),(-2.87,.44),(-2.87,1.97),
            (-1.84,1.97),(-1.84,2.88),(-.56,2.88),(-.56,3.8),(1.06,3.8),
            (1.06,4.48),(4.63,4.48),(4.63,1.08),(3.86,1.08),(3.86,-.25),
            (2.78,-.25),(2.78,-1.11),(1.34,-1.11),(1.97,-1.96),(.61,-1.96),(.61,-2.9),
            (-2.96,-2.9)]
    shape(points,7.85,.85,shade,.075,n='Backing feather')
    for j,(px,w,top,c) in enumerate([(-3.43,1.25,.25,'bc2862'),(-2.27,1.17,1.79,'e43c72'),(-1.13,1.16,2.77,'fa538e'),
                                      (.02,1.15,3.53,'ff73a1'),(1.13,1.08,3.75,'ff98ba'),(2.15,1.06,4.24,'ffadc1'),(3.21,1.06,4.24,'ffcccf')]):
        x2=px+w
        p=[(px,px-.11),(px,top),(x2,top),(x2,x2-.11)]
        shape(p,8.05+(j%2)*.08,.40,fire(c,.32),.036,n='Feather barb')
    for j,(h0,end,c) in enumerate([(-2.66,.47,'dd1454'),(-1.64,1.37,'ff1655'),(-.64,2.70,'ff3662'),(.36,3.57,'ff5484'),(1.36,4.37,'ff7e9f'),(2.36,4.37,'ffbdc3')]):
        e=h0+1.01
        shape([(h0,h0),(end,h0),(end,e),(e,e)],8.11+j*.017,.43,fire(c,.39),.037,n='Feather barb')
    bar((-3.96,-4.15),(3.98,3.91),.53,8.6,.59,fire('fff0cd',1.31),.055,'Ivory shaft')
    bar((-3.02,-3.63),(-3.63,-3.02),.74,8.7,.74,gold,.06)
    small_star(-3.39,3.33,1.34,7.83,flash)
    small_star(3.03,-3.00,1.27,7.92,pop)
    diamond(4.05,-1.93,.48,.48,7.85,glow)

def etherology():
    # A two-colour flux prism aligned by a brass compass.
    band(0,0,8.51,8.51,2.53,.84,7.63,.69,goldDeep,.09)
    band(0,0,8.18,8.18,2.39,.51,7.97,.51,gold,.074)
    for i in range(4):
        a=i*pi/2
        pts=[(0,5.24),(.89,3.87),(0,2.84),(-.89,3.87)]
        shape([(u*cos(a)-v*sin(a),u*sin(a)+v*cos(a)) for u,v in pts],8.25,.94,goldHi,.07,n='Cardinal point')
        panel(-sin(a)*2.71,cos(a)*2.71,.42,3.22,7.94,.52,glow,.035,a)
        panel(-sin(a)*4.03,cos(a)*4.03,.44,.58,8.38,.44,flash,.03,a)
        small_star(3.52*cos(a+pi/4),3.52*sin(a+pi/4),.84,7.88,pop)
    diamond(.29,.29,5.12,7.42,8.31,cu0,.75,.115)
    diamond(.29,.29,4.87,7.04,8.59,goldHi,.56,.11)
    blue=(matte('071866'),fire('002cb8',.56),fire('006eff',1.),fire('00dbff',1.41),fire('adffff',2.24))
    gem(.35,.34,4.26,6.21,8.63,1.39,blue)
    lamp('Blue prism glow','POINT',(.42,-9.24,.15),'30afff',31,1.4)

def ars_nouveau():
    # A gilded crescent with an enchantment star and orbiting focus stones.
    moon=[(1.25,4.67),(-.98,4.67),(-.98,4.17),(-2.42,4.17),(-2.42,3.44),
          (-3.47,3.44),(-3.47,2.44),(-4.22,2.44),(-4.22,1.27),(-4.77,1.27),
          (-4.77,-1.28),(-4.2,-1.28),(-4.2,-2.57),(-3.48,-2.57),(-3.48,-3.45),
          (-2.39,-3.45),(-2.39,-4.18),(-1.26,-4.18),(-1.26,-4.67),(1.54,-4.67),
          (1.54,-4.14),(2.7,-4.14),(2.7,-3.53),(3.58,-3.53),(3.58,-2.72),
          (.44,-2.72),(.44,-2.39),(-.75,-2.39),(-.75,-1.61),(-1.47,-1.61),
          (-1.47,-.61),(-1.79,-.61),(-1.79,1.2),(-1.43,1.2),(-1.43,2.16),
          (-.74,2.16),(-.74,3.1),(.26,3.1),(.26,3.79),(1.25,3.79)]
    shape(moon,7.82,.81,goldDeep,.065,n='Moon well')
    shape(moon,8.26,.62,gold,.056,.03,.13,n='Crescent')
    for x,z,w,h in [(-3.99,.22,.71,2.16),(-3.32,1.95,.74,1.29),(-2.48,2.98,.97,.74),(-1.29,3.77,1.17,.54),(-2.95,-2.35,.93,.84)]:
        panel(x,z,w,h,8.44,.32,goldHi,.04)
    star=[(0,3.81),(.66,1.77),(1.08,1.04),(3.17,.04),(1.10,-.82),(.78,-1.5),
          (0,-3.13),(-.73,-1.41),(-1.12,-.84),(-3.01,.04),(-1.05,.94),(-.64,1.81)]
    shape(star,8.59,.77,glow,.06,1.74,.61,n='Star')
    diamond(1.74,.61,3.46,4.48,8.84,pop,.51,.035)
    diamond(1.74,.61,1.59,2.36,9.05,fire('ffddff',2.8),.43,.04)
    small_star(3.68,3.42,1.08,7.85,pop)
    diamond(-.17,-2.2,.72,1.02,8.55,flash)
    diamond(-2.94,-.66,1.17,1.50,8.67,shade)
    diamond(-2.94,-.66,.79,1.08,8.77,glow)
def bonfires():
    for s in [-1,1]:
        bar((-3.80,-3.35*s*.32-2.95),(3.8,3.35*s*.32-2.95),1.25,8.05+s*.12,1.0,matte('6e2b14'),.13,'Charred wood')
        bar((-3.72,-3.35*s*.32-2.71),(3.72,3.35*s*.32-2.71),.37,8.12+s*.12,.34,matte('bf6333'),.04)
        for side in [-1,1]:
            panel(3.70*side,side*s*.99-2.98,1.25,1.25,8.43+s*.12,.50,matte('ff9951'),.09,s*.35)
            panel(3.70*side,side*s*.99-2.98,.61,.61,8.54+s*.12,.45,cu0,.065,s*.35)
    outer=[(-2.45,-2.31),(-2.45,-1.81),(-3.48,-1.81),(-3.48,-.77),(-4.07,-.77),
           (-4.07,1.77),(-3.26,1.77),(-3.26,.68),(-2.59,.68),(-2.59,1.87),
           (-1.70,1.87),(-1.70,2.93),(-.96,2.93),(-.96,4.95),(.14,4.95),(.14,4.27),
           (1.05,4.27),(1.05,3.38),(1.93,3.38),(1.93,1.39),(2.63,1.39),(2.63,.84),
           (3.17,.84),(3.17,2.31),(3.95,2.31),(3.95,-.63),(3.35,-.63),(3.35,-1.55),
           (2.48,-1.55),(2.48,-2.31),(1.08,-2.31),(1.08,-2.78),(-1.02,-2.78),(-1.02,-2.31)]
    shape(outer,8.48,1.37,fire('f52404',.94),.055,.33,.06,n='Fire')
    shape([(u*.71,v*.77) for u,v in outer],8.75,.65,fire('ff7304',1.27),.045,.33,-.28,n='Fire')
    shape([(-1.43,-2.04),(-1.43,-.11),(-.65,-.11),(-.65,.91),(.33,.91),(.33,1.68),
           (.88,1.68),(.88,-.25),(1.87,-.25),(1.87,-1.88),(.98,-1.88),(.98,-2.31),(-.55,-2.31),(-.55,-2.04)],
           9.02,.52,fire('ffcb23',1.57),.048,.24,-.05,n='Fire')
    diamond(.47,-1.23,1.70,2.61,9.25,flash,.37)
    for x,z,w in [(-2.91,3,.77),(3.36,3.49,.62),(-3.61,2.61,.36),(-2.48,4.21,.38)]:
        panel(x,z,w,w,7.78,.45,pop,.028,.0)


def bosses_of_mass_destruction():
    horn=matte('a78369');shadebone=matte('bb947d')
    for s in [-1,1]:
        for x,z,w,h,m in [(3.14,1.56,2,1.63,horn),(4.10,2.44,1.53,1.63,bone),
                          (4.52,3.54,1.09,1.39,bone),(4.75,4.52,.62,.86,white)]:
            panel(x*s,z,w,h,7.88,.97,m,.10,n='Ivory horn')
        panel(3.21*s,1.62,1.07,1.83,8.13,1.12,gold,.095,-s*.43,n='Horn collar')
    skull=[(-3.39,-1.62),(-3.39,-.68),(-3.72,-.68),(-3.72,1.10),(-2.87,1.10),(-2.87,2.62),
           (-2.03,2.62),(-2.03,3.29),(2.03,3.29),(2.03,2.62),(2.87,2.62),
           (2.87,1.1),(3.72,1.1),(3.72,-.68),(3.39,-.68),(3.39,-1.62),
           (2.51,-1.62),(2.51,-2.36),(-2.51,-2.36),(-2.51,-1.62)]
    shape(skull,8.46,1.44,shadebone,.14,.22,-.23,n='Bone')
    shape(skull,8.81,.70,bone,.095,.22,.11,n='Bone')
    for j in [-1,0,1]:
        panel(1.43*j+.23,-2.93,1.04,2.23 if j==0 else 1.94,8.68,.84,bone,.105,n='Tooth')
    for s in [-1,1]:
        x=.26+1.79*s
        octo(x,-.33,2.51,2.04,.42,8.95,.36,void,.06,n='Socket')
        panel(x+.06,-.21,1.79,.92,9.12,.36,glow,.07,.29*s,n='Eye')
        panel(x+.09,-.15,.62,.79,9.24,.22,flash,.065,n='Eye')
        bar((.26+s*.36,.44),(.26+s*3.06,1.44),.56,9.21,.71,bone,.067,'Brow')
        panel(.34+s*.32,-1.64,.42,.71,8.99,.29,void,.04,.29*s,n='Nose')
    diamond(.31,2.17,1.56,1.83,9.01,cu0)
    diamond(.36,2.19,1.02,1.28,9.14,glow)
    for s in [-1,1]:
        panel(4.44*s,-2.56,.36,2.54,7.44,.44,glow,.04,n='Seal')

def companions():
    # A paw with an inset heart on its largest pad.
    p=[(-3.35,-3.04),(-3.35,-1.92),(-2.62,-1.92),(-2.62,-1.04),(-1.85,-1.04),
        (-1.85,-.22),(-1.10,-.22),(-1.10,.32),(1.10,.32),(1.10,-.22),
        (1.85,-.22),(1.85,-1.04),(2.62,-1.04),(2.62,-1.92),(3.35,-1.92),
        (3.35,-3.04),(2.86,-3.04),(2.86,-3.72),(1.65,-3.72),(1.65,-3.35),
        (.75,-3.35),(.75,-3.01),(-.75,-3.01),(-.75,-3.35),(-1.65,-3.35),(-1.65,-3.72),(-2.86,-3.72),(-2.86,-3.04)]
    shape([(a*1.16,b*1.16) for a,b in p],8.00,1.0,goldDeep,.12,.32,.21,n='Paw casting')
    shape(p,8.41,.84,fire('ff9b19',.66),.12,.37,.14,n='Paw')
    for s in [-1,1]:
        for x,z,w,h,a in [(1.37,2.84,2.22,3.03,-.078),(3.96,1.09,1.79,2.62,-.23)]:
            for u,dp,sz,m in [(.0,7.95,1.15,goldDeep),(.095,8.38,1.0,fire('ffc649',.71))]:
                o=octo(x*s+.24,z+u,w*sz,h*sz,.60,dp,dp-7.03,m,.135,n='Toe')
                o.rotation_euler[1]=-s*a
            panel(x*s-.02,z+h*.32,.75,.38,8.50,.24,flash,.08,s*.13,n='Glint')
    heart(.42,-1.26,.36,8.76,fire('782311',.12),fire('ec3617',.5),False)
    small_star(-4.10,-3.44,.98,7.92,fire('29d4ce',1.64))
    small_star(4.48,-3.35,.86,7.91,fire('29d4ce',1.64))

def heart(x,z,s,d,m,m2,details=True):
    p=[(-4.0,1.95),(-3.07,1.95),(-3.07,2.82),(-1.0,2.82),(-1.0,1.96),(1.0,1.96),
        (1.0,2.82),(3.07,2.82),(3.07,1.95),(4,1.95),(4,.0),(3.02,0),(3.02,-.98),
        (2.02,-.98),(2.02,-1.93),(.99,-1.93),(.99,-2.85),(0.0,-2.85),(-.99,-2.85),
        (-.99,-1.93),(-2.02,-1.93),(-2.02,-.98),(-3.02,-.98),(-3.02,0),(-4.0,0)]
    shape([(a*s,h*s) for a,h in p],d,.65*s,m,.065*s,x,z,n='Heart')
    shape([(a*s*.82,h*s*.82) for a,h in p],d+.31*s,.51*s,m2,.05*s,x,z+.23*s,n='Heart')
    if details:
        panel(x-1.88*s,z+1.65*s,1.45*s,.68*s,d+.54*s,.36,flash,.05)
        panel(x-2.51*s,z+1.04*s,.65*s,.71*s,d+.50*s,.35,flash,.048)
        panel(x+1.8*s,z+.74*s,1.13*s,1.13*s,d+.39*s,.32,mid,.05)

def deeper_and_darker():
    # An echo emerging through two rows of teal sensor ribs.
    band(0,0,7.51,7.51,2.26,.88,7.57,.62,matte('052e48'),.09)
    band(0,0,6.51,6.51,1.91,.37,7.73,.35,glow,.048)
    octo(0,0,5.62,5.62,1.64,7.37,.54,void,.06)
    for s in [-1,1]:
        for x,z,w,h,m in [(3.0,1.14,1.14,2.19,shade),(3.55,1.74,1.54,1.63,mid),(4.18,2.64,1.04,1.27,pop),
                          (4.53,3.52,.66,1.03,flash),(2.8,2.46,.75,.93,glow),(2.76,3.12,.61,.8,pop)]:
            panel(x*s+.13,z,w,h,8.18+.08*z,.95,m,.07,n='Sensor')
        for x,z,w,h in [(3.79,-2.31,.78,1.61),(2.88,-3.19,.85,1.72),(1.92,-3.91,.73,1.29)]:
            panel(x*s,z,w,h,7.96,.79,shade,.065,n='Rib')
            panel(x*s,z+.13,w*.53,h*.83,8.11,.48,glow,.045,n='Rib')
    eye=[(-3.72,0),(-2.86,.52),(-1.63,1.56),(1.63,1.56),(2.86,.52),(3.72,0),
         (2.86,-.52),(1.63,-1.56),(-1.63,-1.56),(-2.86,-.52)]
    shape(eye,8.03,.86,matte('004762'),.09,.15,-.04,n='Iris')
    shape([(a*.87,b*.81) for a,b in eye],8.28,.51,pop,.06,.24,.0,n='Iris')
    diamond(.31,.0,2.28,3.23,8.54,void,.64)
    diamond(.34,0,.79,2.15,8.71,flash,.51)
    for x,z,s in [(-.51,4.01,.57),(-1.65,3.41,.41),(.83,4.51,.49),(.23,-4.01,.60)]:
        diamond(x,z,s,s,7.73,pop)
def neoorigins():
    # A heart with four attuned nodes, as opposed to the feather used for Origins.
    for i in range(4):
        a=pi*.5*i
        rot=lambda u,v:(u*cos(a)-v*sin(a),u*sin(a)+v*cos(a))
        bar(rot(-4.33,0),rot(0,4.33),.75,7.56,.61,goldDeep,.055)
        bar(rot(-4.33,0),rot(0,4.33),.43,7.69,.51,goldHi,.045)
        x,z=rot(.0,4.33)
        diamond(x,z,2.16,2.16,8.07,gold,.94)
        diamond(x,z,1.63,1.63,8.34,fire(['ff5ea9','ac47ff','ff9c18','35c9ff'][i],1.21),.55)
    heart(.46,.19,.91,8.51,matte('077965'),fire('05dca6',.82))
    small_star(3.52,3.37,.97,7.63,flash)
    small_star(-3.17,-3.15,.9,7.65,pop)


def staff_mod():
    # The grip, ribbon, ferrules and the prongs of a gold setting share a diagonal axis.
    def at(u,v=0):
        return (.20+.676*(u-v),.10+.676*(u+v))
    def shaft(u,v,w,h,d,t,m,b=.045):
        panel(*at(u,v),w,h,d,t,m,b,pi/4,n='Staff')
    shaft(-1.85,0,8.35,1.21,7.99,.99,matte('2e184c'),.11)
    shaft(-1.84,.01,8.01,.79,8.22,.65,matte('664e94'),.07)
    shaft(-2.01,.19,7.47,.31,8.31,.45,pop)
    for u,w,h in [(-5.61,.91,1.56),(-3.89,.51,1.36),(-.22,.58,1.51),(.77,.74,2.41)]:
        shaft(u,0,w,h,8.40,1.13,gold,.06)
        shaft(u,.34*h,.73*w,.28*h,8.49,.22,goldHi)
    shaft(-6.31,0,.68,.78,8.26,.80,glow)
    center=at(3.21)
    diamond(*center,5.86,5.86,7.76,goldDeep,.83,.09)
    diamond(*center,5.32,5.32,7.95,gold,.58,.085)
    diamond(*center,4.38,4.38,8.11,shade,.61)
    for s in [-1,1]:
        shaft(2.17,s*1.89,2.68,.59,8.32,1.07,goldHi,.065)
        shaft(3.51,s*1.89,.83,.82,8.45,.95,gold,.055)
        shaft(4.08,s*1.89,.96,.46,8.31,.97,goldHi,.04)
    gem(*center,3.98,4.41,8.18,.92,pal)
    small_star(-3.09,2.36,1.45,7.84,flash)
    small_star(3.49,-2.36,1.15,7.81,pop)
    diamond(-1.7,3.97,.61,.66,7.78,glow)
    diamond(1.34,-3.36,.71,.75,7.78,glow)

def the_aether():
    # Each wing is made from overlapping, separately shaded flight feathers.
    for s in [-1,1]:
        p=[(1.01,.82),(2.81,.82),(2.81,1.71),(3.85,1.71),(3.85,2.57),
           (5.14,2.57),(5.14,.28),(4.65,.28),(4.65,-1.03),(3.88,-1.03),
           (3.88,-2.13),(2.87,-2.13),(2.87,-2.79),(1.40,-2.79)]
        shape([(x*s,z) for x,z in p],7.93,.89,matte('417fc5'),.055,.23,.14,'Wing')
        for j,(x,z) in enumerate([(5.10,2.98),(4.51,.64),(3.78,-1.0)]):
            p=[(1.04,z-1.11),(x-1.24,z-1.11),(x-1.24,z-.6),(x-.73,z-.6),(x-.73,z),
               (x,z),(x,z-1.37),(x-.61,z-1.37),(x-.61,z-1.95),(x-1.37,z-1.95),(x-1.37,z-2.51),(1.04,z-2.51)]
            shape([(x*s,h) for x,h in p],8.21-j*.055,.65,[fire('ffffee',.86),white,fire('90daff',.62)][j],.067,.36,.19,'Feather')
        panel(.34+s*2.38,-1.28,.86,1.28,8.24,.57,goldHi,.045,n='Clasp')
    diamond(.36,-.59,4.52,7.32,8.43,gold,.92)
    diamond(.36,-.59,3.88,6.47,8.54,shade,.53)
    gem(.36,-.54,3.42,5.89,8.56,.86,pal)
    band(.23,3.83,6.11,2.0,.72,.49,8.09,.77,gold,.082,n='Halo')
    band(.25,3.91,5.85,1.74,.65,.26,8.18,.35,fire('ffdb60',1.25),.046,n='Light')
    for s in [-1,1]:small_star(s*3.9+.20,-3.68,1.02,7.82,flash)

def the_twilight_forest():
    # Tiered scenery, with foliage placed in front of the moon and the lakeshore.
    octo(0,0,10.81,10.80,2.18,7.04,.23,matte('201345'),.05,n='Dusk')
    def moon(x,z,s,d,m):
        pts=[(1.32,2.76),(1.32,2.21),(2.26,2.21),(2.26,1.23),(2.78,1.23)]
        p=[]
        for i in range(4):
            a=-pi/2*i
            p.extend([(s*(x*cos(a)-y*sin(a)),s*(x*sin(a)+y*cos(a))) for x,y in pts])
        shape(p,d,.35,m,.055,x,z,n='Moon')
    moon(.52,1.10,1.24,7.30,fire('7344d3',.64))
    moon(.52,1.10,1.03,7.42,fire('b469fc',1.02))
    moon(.18,1.36,.88,7.56,fire('e2a8ff',1.22))
    def fir(x,z,h,d,back,front):
        panel(x,z+.20*h,.083*h,.4*h,d,.41,matte('542232'),.035,n='Trunk')
        p=[(.054,1),(.054,.86),(.123,.86),(.123,.72),(.18,.72),(.18,.61),(.105,.61),
           (.105,.55),(.19,.55),(.19,.46),(.249,.46),(.249,.34),(.154,.34),(.154,.28),(.266,.28),
           (.266,.175),(.32,.175),(.32,.054)]
        shape([(a*h,b*h) for a,b in p]+[(-a*h,b*h) for a,b in reversed(p)],d+.12,.41,back,.043,x,z,n='Pine')
        shape([(-a*h,b*h) for a,b in p]+[(0,.054*h),(0,h)],d+.22,.26,front,.035,x,z,n='Needles')
    fir(-2.60,-3.22,5.97,7.91,matte('034044'),fire('058361',.5))
    fir(3.27,-3.13,5.09,7.94,matte('09435b'),fire('029287',.50))
    fir(.60,-4.13,5.41,8.31,matte('064337'),fire('15b95a',.6))
    for x,z,w in [(-1.4,-3.91,2.11),(2.01,-3.62,1.49),(.13,-4.52,2.18)]:
        panel(x,z,w,.29,8.48,.33,fire('39c8b7',1.04),.038,n='Water')
    for x,z,s in [(-4.05,.29,.45),(-2.42,-.75,.41),(3.23,-1.39,.48),(-1.75,-2.78,.53),(1.27,-2.26,.39)]:
        panel(x,z,s,s,8.84,.34,fire('d4ff30',2.04),.066,n='Firefly')
    for x,z,s in [(-3.01,3.76,1.01),(3.95,3.42,.77)]:
        small_star(x,z,s,7.82,flash)


def setup(i,k):
    global sc,glow0,glow,flash,face,pal,shade,mid,pop,color
    name,colors=series[k]
    sc=bpy.context.scene if i==0 else bpy.data.scenes.new(name)
    sc.name=f'{i+1:02}  {name}'
    sc.render.engine='CYCLES'
    sc.cycles.device='GPU' if GPU else 'CPU'
    sc.cycles.samples=cfg.samples;sc.cycles.max_bounces=4
    sc.cycles.diffuse_bounces=2;sc.cycles.glossy_bounces=2;sc.cycles.caustics_reflective=False
    sc.cycles.caustics_refractive=False
    sc.cycles.use_denoising=False
    sc.cycles.use_adaptive_sampling=True;sc.cycles.adaptive_threshold=.009
    sc.cycles.sample_clamp_indirect=3.0
    sc.render.resolution_percentage=100
    sc.render.resolution_x=sc.render.resolution_y=cfg.size
    sc.render.film_transparent=True
    sc.render.image_settings.file_format='PNG';sc.render.image_settings.color_mode='RGBA'
    sc.render.image_settings.color_depth='8';sc.render.image_settings.compression=75
    sc.render.filepath=str(OUT/(k+'.png'))
    sc.render.dither_intensity=.5
    sc.view_settings.view_transform='AgX';sc.view_settings.look='AgX - Medium High Contrast'
    sc.view_settings.exposure=-.47
    w=bpy.data.worlds.new('Cool studio');sc.world=w;w.use_nodes=True
    bg=w.node_tree.nodes.get('Background')
    bg.inputs['Color'].default_value=rgba('adb8d3');bg.inputs['Strength'].default_value=.56
    group('00  •  Orthographic studio')
    camera=bpy.data.cameras.new('Portrait');camera.type='ORTHO'
    camera.ortho_scale=23.5
    yaw,pitch=radians(21.5),radians(15.7)
    if cfg.view=='front': yaw,pitch=0,0;camera.ortho_scale=19
    if cfg.view=='detail':yaw,pitch=radians(11),radians(8);camera.ortho_scale=20
    pivot=Vector((.035,0,.05))
    pos=Vector((sin(yaw)*cos(pitch),-cos(yaw)*cos(pitch),sin(pitch)))*65+pivot
    cam=place('Portrait camera',camera,pos);aim(cam,pivot);sc.camera=cam
    lamp('Soft box / warm','AREA',(-16,-23,27),'fff0de',12600,14,height=18)
    lamp('Soft box / blue','AREA',(23,-14,9),'c4dbff',4850,13,height=20)
    lamp('Roof light','AREA',(3,5,26),'eff3ff',5000,10,height=8)
    lamp('Rim','AREA',(13,14,12),'afdbff',10200,7,height=14)
    lamp('Amber kicker','AREA',(-18,-5,2),'ffaf6d',2900,5,height=15)
    lamp('Underside bounce','AREA',(-2,-21,-16),'b4cfff',1500,16,height=7)
    a,b,c,d,e=colors.split()
    color=c
    face=material('Deep panel • '+a,a,.27,.39,.09,.19,1.3)
    shade=matte(b)
    glow0=fire(c,.65);glow=fire(c,1.75);mid=fire(c,.70)
    pop=fire(d,1.04);flash=fire(e,1.78)
    pal=(shade,mid,glow,pop,flash)
    lamp('Halo','POINT',(-.4,-7.78,.5),c,125,1.9)
    lamp('Reflected glow','POINT',(0,-11,0),c,48,3.8)
    lamp('Power light','POINT',(0,0,9.3),c,9,.8)
    if cfg.glow>0:
        sc.use_nodes=True;nt=sc.node_tree;nt.nodes.clear()
        inp=nt.nodes.new('CompositorNodeRLayers');inp.scene=sc;inp.location=(-500,0)
        fx=nt.nodes.new('CompositorNodeGlare');fx.glare_type='FOG_GLOW';fx.quality='HIGH';fx.location=(-220,0)
        if 'Strength' in fx.inputs:
            fx.inputs['Threshold'].default_value=1.35
            fx.inputs['Strength'].default_value=cfg.glow
            fx.inputs['Size'].default_value=.47
        else:fx.mix=-1+cfg.glow;fx.threshold=1.35;fx.size=7
        out=nt.nodes.new('CompositorNodeComposite');out.location=(30,0)
        nt.links.new(inp.outputs['Image'],fx.inputs['Image']);nt.links.new(fx.outputs[0],out.inputs[0])
    shell(k)
    group('05  •  '+name)
    globals()[k.replace('-','_')]()

series={
'core': ('Core','211231 48188f 821aff ac4bff d09aff'),
'irons-spells': ("Iron’s Spells ’n Spellbooks",'351415 951628 f33314 ffa738 fff5a5'),
'cc-tweaked': ('CC: Tweaked','072626 08716a 00dc81 76ffb5 caffeb'),
'origins': ('Origins','211237 6f216f de3c98 ff80aa ffdce4'),
'etherology': ('Etherology','291908 90441b ff890e ffcb4b ffe799'),
'ars-nouveau': ('Ars Nouveau','1d1036 4c1a8e c51dff ef77ff ffcdff'),
'bonfires': ('Bonfires','300d0a 952410 ff4a07 ffaa16 fff097'),
'bosses-of-mass-destruction': ('Bosses of Mass Destruction','30121a 90162a ff1129 ff4b35 ffe8bb'),
'companions': ('Companions','27180d 864619 ffa326 ffd754 fff7be'),
'deeper-and-darker': ('Deeper and Darker','071c2a 02435a 04bcda 25fffc aaffef'),
'neoorigins': ('NeoOrigins','051f28 07426a 11c0ba 32f9d4 c1fff2'),
'staff-mod': ('Staff Mod','250e29 6b0c58 f31083 ff68d7 ffdaff'),
'the-aether': ('The Aether','102341 14549d 1e9aff 73d8ff e9faff'),
'the-twilight-forest': ('The Twilight Forest','091b29 09483d 24ce69 9bf662 e1ffbc'),
}
def main():
    keys=list(series) if cfg.models=='all' else cfg.models.split(',')
    for i,k in enumerate(keys):
        setup(i,k)
        print('Built',k,'parts:',len(sc.objects),flush=True)
        if not cfg.no_render:
            bpy.ops.render.render(scene=sc.name,write_still=True)
    if cfg.save:
        for screen in bpy.data.screens:
            for area in screen.areas:
                if area.type=='VIEW_3D':
                    sp=area.spaces.active
                    sp.region_3d.view_perspective='CAMERA'
                    sp.shading.color_type='MATERIAL';sp.shading.light='STUDIO'
                    sp.overlay.show_overlays=False
                    sp.shading.show_cavity=True
        bpy.context.preferences.filepaths.save_version=0
        for scene in bpy.data.scenes:
            scene.render.filepath='//renders/'+scene.name[:2]+'.png'
            scene.use_fake_user=True
        bpy.ops.wm.save_as_mainfile(filepath=str(Path(cfg.save).resolve()),compress=True)

main()
