from common import *
def palette():
    P={}
    P['marble']=mat('marble',(.88,.85,.79),.28,noise=(.30,(.72,.68,.61)))
    P['line']=mat('line',(.48,.42,.33),.4)
    P['edge']=mat('edge',(.78,.72,.62),.35)
    P['kiswa']=mat('kiswa',(.006,.006,.008),.75,bump=(9,.12))
    P['gold']=mat('gold',(.83,.58,.20),.28,1)
    P['gold2']=mat('gold2',(.62,.40,.12),.4,1)
    P['stone']=mat('stone',(.30,.28,.26),.6)
    P['silver']=mat('silver',(.85,.86,.88),.18,1)
    P['black']=mat('blk',(.02,.01,.01),.15)
    P['green']=mat('green',(.01,.34,.14),.35,emit=.25)
    P['glass']=mat('glass',(.95,.97,1),.03,trans=.9)
    return P
W,D,H=12.0,10.6,13.1   # door wall length (x), depth (y), height
def kaaba(P):
    hx,hy=W/2,D/2
    # shadherwan
    box((0,0,.28),(W+1.1,D+1.1,.56),P['marble'],.18); box((0,0,.7),(W+.35,D+.35,.35),P['marble'],.08)
    box((0,0,.8+H/2),(W,D,H),P['kiswa'],.07)
    z=.8+H*.70
    for dz,h,m in((0,.95,'gold'),(.72,.10,'gold2'),(-.72,.10,'gold2')): box((0,0,z+dz),(W+.10+(0 if h>.5 else .04),D+.10+(0 if h>.5 else .04),h),P[m],.02)
    # geometric belt pattern (no imitation script)
    n=16
    for side in range(4):
        L=W if side%2==0 else D
        for i in range(n):
            t=(i+.5)/n*L-L/2; off=(D if side%2==0 else W)/2+.09
            s=-1 if side in(0,3) else 1
            c=(t,s*off,z) if side%2==0 else (s*off,t,z)
            o=box(c,(.30,.05,.30) if side%2==0 else (.05,.30,.30),P['kiswa'],.01,(0,math.radians(45),0) if side%2==0 else (math.radians(45),0,0))
    # small medallions below the belt
    for side in range(4):
        L=W if side%2==0 else D
        for i in range(4):
            t=(i+.5)/4*L-L/2
            if side==0 and i in(0,1): continue
            off=(D if side%2==0 else W)/2+.03; s=-1 if side in(0,3) else 1
            c=(t,s*off,z-1.75) if side%2==0 else (s*off,t,z-1.75)
            box(c,(1.5,.05,.45) if side%2==0 else (.05,1.5,.45),P['gold2'],.02)
    # roof parapet
    box((0,0,.8+H+.12),(W+.05,D+.05,.28),P['marble'],.05); box((0,0,.8+H+.3),(W-1,D-1,.1),P['marble'],.02)
    # door with curtain (near the Black Stone, raised)
    dx=-hx+3.3; dz=.8+2.2+1.7
    box((dx,-hy-.06,dz+1.2),(3.3,.12,6.4),P['gold2'],.05)
    box((dx,-hy-.13,dz+1.2),(2.95,.12,6.0),P['kiswa'],.03)
    for k in range(3): box((dx,-hy-.19,dz+3.6-k*.62),(2.5,.06,.34),P['gold'],.03)
    box((dx,-hy-.20,dz-.1),(2.1,.14,3.5),P['gold'],.05); box((dx,-hy-.29,dz-.1),(.05,.05,3.3),P['gold2'],0)
    for sx in(-.52,.52):
        for sz in(-.8,.8): box((dx+sx,-hy-.28,dz-.1+sz),(.72,.06,1.2),P['gold2'],.03)
    # Black Stone at the (-x,-y) corner in its silver frame
    import mathutils
    o=sphere((-hx-.02,-hy-.02,2.05),.62,P['silver'],(1,1,1.15)); sphere((-hx-.30,-hy-.30,2.05),.33,P['black'],(1,1,1.2))
    # Yemeni corner: plain stone, visible opening of the cover
    box((-hx+.1,hy-.1,2.4),(.5,.5,3.0),P['stone'],.05)
    # Mizab above Hijr
    box((hx+.75,0,.8+H-.1),(1.7,.42,.28),P['gold'],.05)
    # Hijr Ismail: half circle wall
    R=5.6; th=1.15; hh=1.32; cx=hx+2.2; vs=[];fs=[];N=64
    for i in range(N+1):
        a=-math.pi/2+math.pi*i/N
        for r in(R-th,R):
            for zz in(.12,.12+hh): vs.append((cx+r*math.cos(a)*1.12,r*math.sin(a)*.98,zz))
    for i in range(N):
        a=i*4;b=a+4
        fs+=[(a+1,a+3,b+3,b+1),(a+2,b+2,b+3,a+3),(a,a+1,b+1,b),(a,b,b+2,a+2)]
    fs+=[(0,2,3,1),(N*4,N*4+1,N*4+3,N*4+2)]
    o=mesh('hijr',vs,fs,P['marble'],.08)
    cyl((cx,0,.13),4.35,.04,P['edge'],0)
    for a in(-60,0,60):
        a=math.radians(a); x=cx+(R-th/2)*math.cos(a)*1.12; y=(R-th/2)*math.sin(a)
        cyl((x,y,1.75),.22,.6,P['gold'],.03); sphere((x,y,2.15),.26,P['gold'])
def maqam(P,pos=(-1.2,-15.2)):
    x,y=pos
    cyl((x,y,.22),1.15,.35,P['marble'],.06); cyl((x,y,.75),.85,.75,P['stone'],.08)
    cyl((x,y,2.2),.78,2.2,P['glass'],.02,8)
    for i in range(8):
        a=math.pi/4*i; cyl((x+.8*math.cos(a),y+.8*math.sin(a),2.2),.07,2.3,P['gold'],0,12)
    cyl((x,y,3.42),.98,.2,P['gold'],.04); sphere((x,y,3.5),.86,P['gold'],(1,1,.95)); cyl((x,y,4.65),.06,.8,P['gold'],0,12)
def floor(P,R=25.5):
    cyl((0,0,-.55),R,1.2,P['marble'],.25,192); cyl((0,0,-1.35),R+.9,.8,P['edge'],.25,192)
    for r in(11.4,14,16.6,19.2,21.8,24.4): ring((0,0,.055),r,.035,P['line'],.012)
    for i in range(48):
        a=2*math.pi*i/48; r0,r1=11.4,24.4; m=(r0+r1)/2
        box((m*math.cos(a),m*math.sin(a),.052),(r1-r0,.05,.012),P['line'],0,(0,0,a))
def startline(P):
    # line from the Black Stone outwards, green marker = start of each round
    hx,hy=W/2,D/2; a=math.atan2(-1,-1); r0,r1=10.0,24.2; m=(r0+r1)/2
    box((m*math.cos(a),m*math.sin(a),.09),(r1-r0,.34,.05),P['green'],.02,(0,0,a))
    x,y=24.0*math.cos(a),24.0*math.sin(a); cyl((x,y,1.4),.28,2.7,P['silver'],.04); sphere((x,y,3.0),.55,P['green'])
def lights():
    light((-28,-30,48),(0,0,3),34000,9,(1,.90,.76)); light((34,-22,30),(0,0,4),5000,22,(.86,.92,1)); light((6,36,34),(0,0,8),8000,12,(1,.97,.92))
