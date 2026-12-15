"""Software inspection of the static mesh. Orthographic, no game shaders."""
from pathlib import Path
import json, numpy as np
from PIL import Image,ImageDraw,ImageFont
import os
# Run from the checkout root. Set RESONANCE_FONT to a CJK font on non-Windows hosts.
FONT=os.getenv('RESONANCE_FONT','C:/Windows/Fonts/msyh.ttc')
A=Path('src/main/resources/assets/overload_sim')
def read(p):return json.loads((A/p).read_text(encoding='utf8'))
def tex(t):return Image.open(A/('textures/'+t+'.png')).convert('RGBA')
textures={}
def cube(c):
    x,y,z=c['from'];X,Y,Z=c['to']
    return dict(north=[[X,Y,z],[X,y,z],[x,y,z],[x,Y,z]],south=[[x,Y,Z],[x,y,Z],[X,y,Z],[X,Y,Z]],
                west=[[x,Y,z],[x,y,z],[x,y,Z],[x,Y,Z]],east=[[X,Y,Z],[X,y,Z],[X,y,z],[X,Y,z]],
                up=[[x,Y,z],[x,Y,Z],[X,Y,Z],[X,Y,z]],down=[[x,y,Z],[x,y,z],[X,y,z],[X,y,Z]])
def render(meshes,w,scale,angle=.55,elev=.35):
    col=np.zeros((w,w,4),float)
    depth=np.full((w,w),-1000.)
    u=np.array([np.cos(angle),0,np.sin(angle)])
    v=np.array([np.sin(angle)*np.sin(elev),-np.cos(elev),-np.sin(elev)*np.cos(angle)])
    cam=np.cross(u,v)
    trans=[]
    def face(pts,uv,texture,glass=False):
        if texture not in textures:textures[texture]=np.array(tex(texture))
        t=textures[texture];p=np.array(pts);a,b,c,d=p
        n=np.cross(b-a,c-a);n=n/np.linalg.norm(n)
        if not glass and cam@n<=.001:return
        light=1 if glass else .79+.21*n[1]-.11*n[2]
        proj=p@np.array([u,v]).T*scale+w/2
        lo=np.maximum(0,np.floor(proj.min(0)).astype(int));hi=np.minimum(w,np.ceil(proj.max(0)).astype(int))
        if np.any(hi<=lo):return
        sl=np.s_[lo[1]:hi[1],lo[0]:hi[0]]
        y,x=np.mgrid[lo[1]:hi[1],lo[0]:hi[0]]
        ab=np.array([proj[1]-proj[0],proj[2]-proj[0]])
        if abs(np.linalg.det(ab))<.00001:return
        coord=(np.stack([x+.5,y+.5],axis=-1)-proj[0])@np.linalg.inv(ab)
        i,j=coord[:,:,0],coord[:,:,1]
        valid=(i>=-1e-5)&(j>=-1e-5)&(i+j<=1.00001)
        z=(a@cam)+i*((b-a)@cam)+j*((c-a)@cam)
        valid&=z>depth[sl]-.0001
        coords=np.array(uv)
        sample=coords[0]+coord@(coords[1:3]-coords[0])
        rgb=t[np.clip(sample[:,:,1].astype(int),0,t.shape[0]-1),np.clip(sample[:,:,0].astype(int),0,t.shape[1]-1)].astype(float)
        rgb[:,:,:3]*=light
        if glass:
            alpha=rgb[:,:,3:]/255.
            rgb=rgb*alpha+col[sl]*(1-alpha)
            rgb[:,:,3]=np.maximum(col[sl][:,:,3],60)
        col[sl][valid]=rgb[valid];depth[sl][valid]=z[valid]
    def quad(p,uv,t,g=False):
        face(p,uv,t,g)
        if p[2]!=p[3]:face([p[0],p[2],p[3],p[1]],[uv[0],uv[2],uv[3],uv[1]],t,g)
    for mesh in meshes:
        for c in mesh['boxes']:
            for k,f in c['faces'].items():
                x,y,X,Y=f['uv'];uv=[[x,y],[x,Y],[X,Y],[X,y]]
                r=f.get('rotation',0)//90
                quad(cube(c)[k],uv[r:]+uv[:r],f.get('texture',mesh['texture']))
        for q in mesh['panes']:
            if q['glass']:trans.append(q)
            else:quad(q['vertices'],q['uv'],q['texture'])
    for q in sorted(trans,key=lambda q:np.mean(q['vertices'],axis=0)@cam):
        quad(q['vertices'],q['uv'],q['texture'],True)
    return Image.fromarray(np.clip(col,0,255).astype('uint8'))
def physical(k,delta):
    model=read('models/block/laser_resonance_'+k+'.json')
    for c in model['elements']:
        for key in ['from','to']:c[key]=[a+b for a,b in zip(c[key],delta)]
        for f in c['faces'].values():
            f['uv']=[v*2 for v in f['uv']]
            f['texture']=model['textures'][f['texture'][1:]].split(':')[1]
    return dict(texture='',boxes=model['elements'],panes=[])
canvas=Image.new('RGBA',(1350,850),'#191226');d=ImageDraw.Draw(canvas)
def text(x,y,st,size=22,color='#f6ddff'):
    font=ImageFont.truetype(FONT,size)
    d.text((x,y),st,font=font,fill=color)
ch=read('resonance_art/chamber.json')
ports=[]
for axis in range(3):
    for sign in (-1,1):
        delta=[-8]*3
        delta[axis]+=48*sign
        ports.append(physical('port',delta))
canvas.alpha_composite(render([ch,*ports,physical('chamber',[-8,-56,-56]),read('resonance_art/crystal_idle.json')],810,4.25,.57,.32),(4,46))
text(38,24,'闪电科技：模拟    /    激光共振加工室',29)
text(40,783,'0.2.3-alpha.3     ·     静态模型预览    /    未模拟游戏内灯效',17,'#c39ede')
for i,(k,n) in enumerate(zip(['chamber','frame','glass','port'],['控制器','共振框架','通光玻璃','进料光口'])):
    x=816+(i%2)*258;y=36+(i//2)*226
    d.rounded_rectangle((x,y,x+237,y+207),radius=14,fill='#291d3e')
    canvas.alpha_composite(render([physical(k,[-8,-8,-8])],170,5.9),(x+34,y+4))
    text(x+118-10*len(n),y+169,n,20)
text(825,508,'共振晶体   /   物品图标与立体模型',22)
for i in range(3):
    x=831+171*i
    canvas.alpha_composite(tex('item/resonance_crystal_t'+str(i+1)).resize((96,96),Image.Resampling.NEAREST),(x+23,560))
    canvas.alpha_composite(render([read('resonance_art/crystal_t'+str(i+1)+'.json')],165,4.6,.43,.22),(x-10,660))
canvas.convert('RGB').save('art/resonance-art/alpha3-preview.png')

# Full-size front port, including the adjoining pane and the other five ports.
detail=Image.new('RGBA',(840,420),'#241932')
canvas=detail
d=ImageDraw.Draw(detail)
for i,meshes in enumerate(([physical('port',[-8]*3)], [ch,*ports])):
    x=i*420
    d.rounded_rectangle((x+7,6,x+413,411),radius=16,fill='#302242')
    if i:
        import copy
        meshes=copy.deepcopy(meshes)
        for mesh in meshes:
            for c in mesh['boxes']:
                for key in ['from','to']:c[key][2]+=48
            for pane in mesh['panes']:
                for pt in pane['vertices']:pt[2]+=48
    detail.alpha_composite(render(meshes,352,12.5,.57,.32),(x+34,10))
    text(x+130,360,('独立进料光口','成型后的光口')[i],24)
detail.convert('RGB').save('art/resonance-art/alpha3-port.png')
