"""Flight-pose preview for the Young Wyvern (cruise, downstroke front, upstroke front, dive). Mirrors the wing
math in YoungWyvernModel.setupAnim and Wingbeat. Run from the repo root: python tools/mobs/wyvern_flight_preview.py out.png
With "beat" as second argument: one whole beat in eight steps of equal time, seen from the front."""
import sys, math
sys.path.insert(0,'tools/mobs'); import wyvern as W
from mobmodel import render
from PIL import Image
root=W.build(); W.pack(root,256,256); tex,_=W.paint(root)
def eased(v):
    v=max(0,min(1,v)); return v*v*(3-2*v)*0.5+v*0.5
def warped(clock): return clock-0.25*math.sin(clock)
def elbow(p): return eased(-math.cos(p-0.15))
def wrist(p): return eased((0.3-math.cos(p-0.2))/1.3)
def pose(pp, wind=1.0, flapAmp=0.6, dive=0, bank=0):
    P={}
    flap=math.sin(pp)
    P['body']=(0,0,bank*0.6)
    for side,s in (('left',1),('right',-1)):
        P[f'{side}_wing_arm']=(0, -s*dive*0.9-s*elbow(pp)*flapAmp*0.70, s*(flap+0.25)*flapAmp*1.45 + bank*0.35 - s*dive*0.35)
        P[f'{side}_wing_forearm']=(0,-s*dive*0.7+s*elbow(pp)*flapAmp*1.15,s*math.sin(pp-0.7)*flapAmp*0.6)
        P[f'{side}_wing_hand']=(0,s*dive*0.9-s*wrist(pp)*flapAmp*1.75,s*math.sin(pp-1.3)*flapAmp*0.45+s*wrist(pp)*flapAmp*0.35)
        tags=[('arm_mem',2,0,.25),('fore_mem',2,.25,.5)]+[(f'mem_{k}',3,.5,1) for k in range(4)]
        idx=0
        for tag,n,a,b in tags:
            for i in range(n):
                out=a+(b-a)*(i+.5)/n
                fill=wind*(0.08+0.10*out); beat=math.cos(pp-out*0.5)*flapAmp*(0.15+0.2*out)
                P[f'{side}_{tag}_{i}']=(fill+beat,0,0)
                P[f'{side}_{tag}_{i}_edge']=(fill*0.8+math.cos(pp-out*0.5-0.6)*flapAmp*0.2+math.sin(idx*1.7)*0.06*wind,0,0)
                idx+=1
    for side in ('left','right'):
        P[f'{side}_thigh']=(0.9*1.0,0,0); P[f'{side}_ankle']=(0.5,0,0); P[f'{side}_foot']=(0.6,0,0)
    return P
if len(sys.argv) > 2 and sys.argv[2]=='beat':
    out=Image.new('RGB',(2400,1100))
    for n in range(8):
        im=render(root,tex,pose(warped(-math.pi/2+n*math.pi/4)),view=(0,8),size=(600,550),scale=2.9,ground=False)
        out.paste(im,((n%4)*600,(n//4)*550))
    out.save(sys.argv[1]); sys.exit()
out=Image.new('RGB',(2000,1520))
for n,(pp,v,extra) in enumerate([(0,(25,30),{}),(math.pi/2,(0,8),{}),(math.pi*1.5,(0,8),{}),(0.3,(30,30),{'dive':1.0})]):
    im=render(root,tex,pose(pp,**extra),view=v,size=(1000,760),scale=5.0,ground=False)
    out.paste(im,((n%2)*1000,(n//2)*760))
out.save(sys.argv[1] if len(sys.argv) > 1 else 'wyvern_wings_flight.png')
