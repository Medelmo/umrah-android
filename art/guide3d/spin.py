from kaaba import *
import sys
n=int(sys.argv[1]); a0=int(sys.argv[2]) if len(sys.argv)>2 else 0
s=reset(480,480,28); P=palette()
cyl((0.6,0,-.55),18.6,1.2,P['marble'],.25,192); cyl((0.6,0,-1.35),19.3,.8,P['edge'],.25,192)
for r in(12.6,15,17.4): ring((0.6,0,.055),r,.05,P['line'],.012)
kaaba(P); 
cam=camera((0,-66,34),(0,0,4.2),58)
# the camera turns, the light turns with it: every frame is lit equally well
piv=bpy.data.objects.new('p',None); bpy.context.collection.objects.link(piv); cam.parent=piv
light((-28,-30,48),(0,0,3),34000,9,(1,.90,.76)); light((34,-22,30),(0,0,4),6000,22,(.86,.92,1)); light((6,36,34),(0,0,8),8000,12,(1,.97,.92))
for o in list(bpy.data.objects):
    if o.type=='LIGHT': o.parent=piv
for i in range(a0,n):
    piv.rotation_euler=(0,0,math.radians(-25-360*i/36)); render(f'spin/{i:02d}.png')
