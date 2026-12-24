from kaaba import *
import sys, random
q=sys.argv[1] if len(sys.argv)>1 else 'draft'
s=reset(1080,680,24 if q=='draft' else 96)
if q=='draft': s.render.resolution_percentage=60
P=palette(); rock=mat('rock',(.42,.30,.20),.85,bump=(3,.6),noise=(1.2,(.26,.18,.12)))
L=18.5
box((0,0,-.55),(2*L+16,17,1.2),P['marble'],.5); box((0,0,-1.35),(2*L+17.4,18.4,.8),P['edge'],.5)
for x in range(-24,25,4): box((x,0,.055),(.06,15,.012),P['line'],0)
for y in(-3.6,0,3.6): box((0,y,.055),(2*L+4,.06,.012),P['line'],0)
random.seed(4)
def hill(x,hgt):
    import mathutils
    for (dx,dy,r,sz) in((0,0,5.0,hgt),(-1.6,2.6,3.3,hgt*.72),(1.8,-2.4,3.0,hgt*.62),(1.2,2.8,2.6,hgt*.5),(-2.4,-2.2,2.7,hgt*.55)):
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=5,radius=1,location=(x+dx,dy,0)); o=bpy.context.object
        for v in o.data.vertices:
            n=mathutils.noise.fractal(v.co*1.9+mathutils.Vector((x,dy,dx)),1,2,4); v.co*=1+.22*n
        o.scale=(r,r,sz); fin(o,rock,0,False)
hill(-L,5.6); hill(L,4.4)
# arcade at the back
for i in range(9):
    x=-16+i*4; cyl((x,7.4,3),.3,6,P['marble'],.04,24); box((x,7.4,6.1),(1.0,1.0,.3),P['gold'],.04); box((x,7.4,.3),(1.0,1.0,.5),P['edge'],.04)
box((0,7.4,6.6),(37,1.1,.7),P['marble'],.08); box((0,6.83,6.6),(37,.06,.22),P['gold'],0)
# green section (nearer to Safa)
g0,g1=-9.5,-2.0
box(((g0+g1)/2,0,.075),(g1-g0,14.2,.03),mat('greenfloor',(.30,.55,.38),.4),0)
for x in(g0,g1):
    for y in(-6.9,5.9): cyl((x,y,2.4),.26,4.8,P['silver'],.03,24); box((x,y,4.9),(.55,.55,.5),P['green'],.08)
    box((x,-.5,5.0),(.22,12.8,.22),P['green'],.05)
light((-28,-34,46),(0,0,2),40000,10,(1,.90,.76)); light((40,-24,30),(0,0,2),7000,24,(.86,.92,1)); light((6,36,34),(0,0,6),9000,14,(1,.97,.92))
cam=camera((-14,-78,46),(0,-1.0,.2),55)
A,B=-L+5.8,L-5.8
out=[(A+(B-A)*i/60,-2.4,.5) for i in range(61)]; back=[(B-(B-A)*i/60,2.0,.5) for i in range(61)]
bpy.context.view_layer.update()
j={'out':project(cam,out),'back':project(cam,back),'labels':{k:project(cam,[p])[0] for k,p in {'safa':(-L,0,7.2),'marwa':(L,0,6.2),'green':((g0+g1)/2,-.5,6.0)}.items()},'green':[round((g0-A)/(B-A),3),round((g1-A)/(B-A),3)]}
json.dump(j,open(OUT+'sai.json','w')); print(j['labels'],j['green'])
render('sai_'+q+'.png')
