from kaaba import *
import sys
which=sys.argv[1]; q=sys.argv[2] if len(sys.argv)>2 else 'draft'
s=reset(960,720,24 if q=='draft' else 80)
if q=='draft': s.render.resolution_percentage=50
P=palette()
def stage(r=5.2):
    cyl((0,0,-.25),r,.5,P['marble'],.12,160); cyl((0,0,-.62),r+.35,.3,P['edge'],.1,160)
def kit(f=1): light((-9,-10,14),(0,0,1),1900*f,3.5,(1,.90,.76)); light((11,-7,9),(0,0,1),420*f,8,(.86,.92,1)); light((2,11,11),(0,0,1),700*f,5,(1,.97,.92))
if which=='ihram':
    stage(); cl=mat('cloth',(.93,.92,.89),.95,bump=(160,.25)); 
    for i in range(5):
        o=box((-1.1,0.3,.17+i*.29),(4.1-.05*i,3.0-.04*i,.27),cl,.13,(0,0,math.radians(8+(-1)**i*1.0)))
    for i in range(3):
        o=box((-1.0,.35,1.64+i*.24),(3.2-.05*i,2.3,.23),cl,.11,(0,0,math.radians(-6+(-1)**i)))
    # rolled towel + sandals
    bpy.ops.mesh.primitive_cylinder_add(vertices=64,radius=.55,depth=3.0,location=(-.9,.35,2.75),rotation=(0,math.pi/2,math.radians(-6))); fin(bpy.context.object,cl,.16,True)
    le=mat('leather',(.34,.19,.10),.55); le2=mat('sole',(.16,.10,.07),.7)
    for k,(x,y,r) in enumerate(((2.5,-1.3,12),(3.65,-1.05,4))):
        for (dy,rr,sy) in((-.62,.46,1.15),(.62,.38,1.1),(0,.36,1.9)):
            a=math.radians(r); o=cyl((x-dy*math.sin(a),y+dy*math.cos(a),.10),rr,.18,le2,.04,64); o.scale=(1,sy,1); o.rotation_euler=(0,0,a)
        for dy,w in((-.55,.95),(.1,.85)):
            a=math.radians(r); bpy.ops.mesh.primitive_torus_add(major_radius=w/2,minor_radius=.085,location=(x-dy*math.sin(a),y+dy*math.cos(a),.18),rotation=(math.pi/2,0,a)); o=bpy.context.object; o.scale=(1,.75,2.0); fin(o,le,0,True)
    kit(); camera((-5,-14,8.6),(0.35,0,.45),42)
if which=='zamzam':
    stage(); gl=mat('gl',(.93,.93,.90),.3); wa=mat('water',(.30,.62,.78),.05); st=mat('steel',(.75,.72,.66),.28,1)
    def cup(x,y,h,r):
        vs=[];fs=[];N=72; prof=[(r*.72,0),(r,h),(r*.93,h),(r*.66,.12)]
        for i in range(N):
            a=2*math.pi*i/N
            for (rr,z) in prof: vs.append((x+rr*math.cos(a),y+rr*math.sin(a),z+.02))
        c0=len(vs); vs+= [(x,y,.02),(x,y,.14)]
        for i in range(N):
            a=i*4;b=((i+1)%N)*4
            for k in range(3): fs.append((a+k,b+k,b+k+1,a+k+1))
            fs+=[(c0,b,a),(c0+1,a+3,b+3)]
        o=mesh('cup',vs,fs,gl); 
        for p in o.data.polygons: p.use_smooth=len(p.vertices)==4
        cyl((x,y,.15+h*.41),r*.66,h*.80,wa,.02,72,r*.885)
    cup(-2.0,-1.2,1.7,.78); cup(-.35,-2.0,1.7,.78)
    # dispenser
    cyl((1.3,.6,2.35),1.65,3.9,mat('sand',(.80,.66,.42),.45),.12,96); cyl((1.3,.6,.2),1.8,.4,P['gold'],.08); cyl((1.3,.6,4.42),1.75,.3,P['gold'],.08); sphere((1.3,.6,4.5),1.45,mat('sand2',(.84,.71,.48),.4),(1,1,.42)); sphere((1.3,.6,5.2),.2,P['gold'])
    ring((1.3,.6,3.3),1.66,.06,P['gold'],.06); ring((1.3,.6,1.2),1.66,.06,P['gold'],.06)
    a=math.radians(238); x,y=1.3+1.85*math.cos(a),.6+1.85*math.sin(a)
    bpy.ops.mesh.primitive_cylinder_add(radius=.13,depth=.7,location=(x,y,1.75),rotation=(0,math.pi/2,a)); fin(bpy.context.object,st,.03,True)
    x2,y2=1.3+2.1*math.cos(a),.6+2.1*math.sin(a); cyl((x2,y2,1.58),.11,.42,st,.03,32); box((x2,y2,2.02),(.12,.5,.12),st,.04,(0,0,a))
    kit(); camera((-6,-15,7.6),(0,-.1,1.45),42)
if which=='hair':
    stage(); st=mat('steel',(.80,.80,.82),.18,1); hd=mat('handle',(.10,.32,.26),.35)
    # scissors, slightly opened, lying flat
    def blade(sg,z):
        a=math.radians(90-sg*13); ca,sa=math.cos(a),math.sin(a)
        def T(u,v): return (-.9+u*ca-v*sa, .2+u*sa+v*ca)
        prof=[(-.5,-.16),(-.5,.18),(3.3,.02),(3.35,-.03),(1.8,-.20)]
        v=[(*T(u,w*sg),z) for u,w in prof]+[(*T(u,w*sg),z+.10) for u,w in prof]; n=len(prof)
        f=[tuple(range(n)),tuple(range(2*n-1,n-1,-1))]+[(i,i+n,(i+1)%n+n,(i+1)%n) for i in range(n)]
        me=mesh('blade',v,f,st,.02); bpy.context.view_layer.objects.active=me; me.select_set(True); bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.mesh.normals_make_consistent(inside=False); bpy.ops.object.mode_set(mode='OBJECT')
        p,r=T(-.4,.0),T(-1.6,.16*sg); m=((p[0]+r[0])/2,(p[1]+r[1])/2); an=math.atan2(r[1]-p[1],r[0]-p[0])
        box((*m,z+.05),(1.35,.22,.16),st,.06,(0,0,an))
        c=T(-2.25,.30*sg); bpy.ops.mesh.primitive_torus_add(major_radius=.62,minor_radius=.15,location=(*c,z+.09),rotation=(0,0,a)); o=bpy.context.object; o.scale=(1.18,.9,1); fin(o,hd,0,True)
    blade(1,.06); blade(-1,.19); cyl((-.9,.2,.33),.17,.1,P['gold'],.03,48)
    # a cut lock of hair
    hm=mat('hair',(.045,.025,.015),.4)
    import random; random.seed(2)
    for i in range(130):
        c=bpy.data.curves.new('h','CURVE'); c.dimensions='3D'; c.bevel_depth=.014; sp=c.splines.new('BEZIER'); sp.bezier_points.add(2)
        t=random.gauss(0,.17); w=random.gauss(0,.10)+.16
        pts=[(1.2+t*.35,-1.5,.05+w*.5),(2.35+t,.1,.09+w),(1.75+t*1.5,1.75+random.uniform(-.15,.15),.05+w*.45)]
        for bp,p in zip(sp.bezier_points,pts): bp.co=p; bp.handle_left_type=bp.handle_right_type='AUTO'
        o=bpy.data.objects.new('h',c); bpy.context.collection.objects.link(o); c.materials.append(hm)
    cyl((1.33,-1.08,.17),.23,.22,P['gold'],.03,48).rotation_euler=(math.radians(90),0,math.radians(-28))
    kit(); camera((-3.4,-12,11),(0.1,-.25,-.2),44)
if which=='miqat':
    # globe segment replaced by a small landscape: line on the ground, plane above
    sand=mat('sand',(.74,.56,.35),.95,bump=(2.2,.5),noise=(.5,(.60,.43,.26))); cyl((0,0,-.3),5.4,.6,sand,.12,160); cyl((0,0,-.75),5.7,.35,P['edge'],.1,160)
    import mathutils
    for (x,y,r,h) in((3.0,2.6,1.5,1.5),(4.0,1.0,1.0,.9),(1.4,3.6,1.3,1.1),(-3.5,2.4,1.2,.8)):
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=5,radius=1,location=(x,y,-.1)); o=bpy.context.object
        for v in o.data.vertices: v.co*=1+.3*mathutils.noise.fractal(v.co*1.8+mathutils.Vector((x,y,0)),1,2,4)
        o.scale=(r,r,h); fin(o,sand)
    for i in range(11):
        y=-4.6+i*.92; box((-.2,y,.03),(.2,.6,.06),P['green'],.02)
    wh=mat('white',(.93,.93,.92),.25); gr=mat('tail',(.03,.33,.24),.3); dk=mat('win',(.05,.08,.12),.2)
    piv=bpy.data.objects.new('plane',None); bpy.context.collection.objects.link(piv); parts=[]
    bpy.ops.mesh.primitive_uv_sphere_add(segments=64,ring_count=48,radius=1); o=bpy.context.object; o.scale=(2.6,.40,.40); parts.append(fin(o,wh,0,True))
    def wing(pts,t,m):
        n=len(pts); v=[(x,y,z-t/2) for x,y,z in pts]+[(x,y,z+t/2) for x,y,z in pts]; f=[tuple(range(n)),tuple(range(2*n-1,n-1,-1))]+[(i,i+n,(i+1)%n+n,(i+1)%n) for i in range(n)]
        o=mesh('w',v,f,m,.02); bpy.context.view_layer.objects.active=o; bpy.ops.object.select_all(action='DESELECT'); o.select_set(True); bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.mesh.normals_make_consistent(inside=False); bpy.ops.object.mode_set(mode='OBJECT'); parts.append(o)
    for sg in(1,-1):
        wing([(.75,.25*sg,-.12),(-.35,.25*sg,-.12),(-1.0,2.5*sg,.10),(-.65,2.5*sg,.10)],.07,wh)
        wing([(-1.75,.1*sg,.12),(-2.3,.1*sg,.12),(-2.6,.95*sg,.18),(-2.3,.95*sg,.18)],.05,wh)
        bpy.ops.mesh.primitive_cylinder_add(vertices=48,radius=.19,depth=.75,location=(.35,.95*sg,-.33),rotation=(0,math.pi/2,0)); parts.append(fin(bpy.context.object,gr,.04,True))
    v=[(-1.55,-.03,.28),(-2.35,-.03,.22),(-2.75,-.03,1.25),(-2.40,-.03,1.25)]; v+=[(x,.03,z) for x,_,z in v]
    f=[(0,1,2,3),(7,6,5,4)]+[(i,i+4,(i+1)%4+4,(i+1)%4) for i in range(4)]; parts.append(mesh('fin',v,f,gr,.01))
    for i in range(16):
        x=1.7-i*.22; r=.40*math.sqrt(max(0,1-(x/2.6)**2))
        for sg in(1,-1): parts.append(box((x,sg*r*.965,.11),(.09,.03,.11),dk,.01))
    for o in parts: o.parent=piv
    piv.location=(-1.0,-.4,3.0); piv.rotation_euler=(math.radians(-10),math.radians(3),math.radians(14)); piv.scale=(1.05,)*3
    kit(1.1); camera((-4.5,-15,8.4),(0,0,1.05),38.5)
render(which+'_'+q+'.png')
