import math,random
def rot(x,y,z,v):
    a,b,c=v
    b,c=b*math.cos(x)-c*math.sin(x),b*math.sin(x)+c*math.cos(x)
    a,c=a*math.cos(y)+c*math.sin(y),-a*math.sin(y)+c*math.cos(y)
    a,b=a*math.cos(z)-b*math.sin(z),a*math.sin(z)+b*math.cos(z)
    return a,b,c
def hand(x,y,z,e,h=5.2):
    # right arm: pivot (-5,2,0); elbow (-1,4,0); hand h below elbow, bent by -e
    lo=(0,h*math.cos(-e),h*math.sin(-e))
    p=rot(x,y,z,(-1+lo[0],4+lo[1],lo[2])); el=rot(x,y,z,(-1,4,0))
    return tuple(a+b for a,b in zip(p,(-5,2,0))),tuple(a+b for a,b in zip(el,(-5,2,0)))
def solve(t,elbow=None,seed=(-1,-.2,.2,1.0),lim=((-3,.9),(-1.1,.9),(-.4,1.4),(0,2.1))):
    best=None;rnd=random.Random(1)
    def cost(q):
        p,el=hand(*q); c=sum((a-b)**2 for a,b in zip(p,t))
        if elbow: c+=.12*sum((a-b)**2 for a,b in zip(el,elbow))
        return c+.05*sum((a-b)**2 for a,b in zip(q,seed))
    for s in range(12):
        q=list(seed) if s==0 else [rnd.uniform(*l) for l in lim]; c=cost(q);st=.5
        for _ in range(4000):
            n=[min(l[1],max(l[0],a+rnd.gauss(0,st))) for a,l in zip(q,lim)];d=cost(n)
            if d<c:q,c=n,d
            else: st=max(.004,st*.997)
        if best is None or c<best[0]:best=(c,q)
    q=best[1];p,el=hand(*q)
    return [round(a,2) for a in q],[round(a,1) for a in p],[round(a,1) for a in el]
T={'whistle(mouth)':((-1.2,-1.5,-5.5),(-8,3,-3)),'yawn':((-.5,-1.2,-5.8),(-8,4,-3)),
'halt palm':((-4.5,0.5,-9),None),'point':((-4,1.5,-9),None),
'beckon out':((-5,5,-8),(-7,6,-2)),'beckon in':((-4.5,1,-5.5),(-7,6,-1.5)),
'askhand':((-4,7,-7.5),(-6.5,6.5,-1)),'salute':((-4.6,-5,-4),(-10,1,-1)),
'scratchhead':((-4.4,-6,1),(-10,-1,-1)),'neck':((-2.5,0,4.6),(-9,-1,-1)),
'chin':((-1.5,0.4,-5),(-6.5,6,-2)),'hip':((-5.2,10,-1),(-10,6.5,1.5)),
'heart':((-.5,5,-4),(-7.5,5.5,-1)),'clap':((-.2,5,-6.5),(-7,6,-1)),'brow':((-1.5,-5,-5.5),(-8.5,1,-3)),
'pocket':((-5.3,10.6,-2),(-7,6.2,1)),'stomach':((-1.5,8.5,-4),(-7.5,6,0)),'laughbelly':((-2,8,-4),(-8,6,0)),
'checkhand':((-2.5,4.5,-7),(-6.5,6,-1.5)),'collar':((-1.4,1.8,-4),(-7.5,5,-2)),'rubarms':((3,5,-4),(-5.5,6,-2.5)),'elbowbehind':((0,9,3),(-7,5.5,2))}
for k,(t,e) in T.items():
    print(k,*solve(t,e))
