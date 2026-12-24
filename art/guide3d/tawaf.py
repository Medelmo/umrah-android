from kaaba import *
import sys
q=sys.argv[1] if len(sys.argv)>1 else 'draft'
s=reset(1080,840,24 if q=='draft' else 96)
if q=='draft': s.render.resolution_percentage=60
P=palette(); floor(P); kaaba(P); maqam(P); startline(P); lights()
cam=camera((-23,-66,50),(0,-1.2,-1.2),54)
# round path: starts at the start line, counter-clockwise, outside of the Hijr
pts=[]
for i in range(121):
    a=math.radians(225)+2*math.pi*i/120
    pts.append((18.0*math.cos(a),18.0*math.sin(a),.35))
bpy.context.view_layer.update()
hx,hy=W/2,D/2
j={'path':project(cam,pts),'labels':{k:project(cam,[p])[0] for k,p in {'blackStone':(-hx-.6,-hy-.6,2.3),'door':(-hx+3.3,-hy-.6,4.6),'hijr':(hx+8.9,0,1.5),'maqam':(-1.2,-15.2,5.2),'yemeni':(-hx-.3,hy+.3,3.4),'start':(-16.97,-16.97,3.7)}.items()}}
json.dump(j,open(OUT+'tawaf.json','w')); print(j['labels'])
render('tawaf_'+q+'.png')
