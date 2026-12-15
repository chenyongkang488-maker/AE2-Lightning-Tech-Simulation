"""Reproducible pixel artwork and shared formed geometry; never writes gameplay data.

One model unit is 1/16 block. chamber.json is the authority for both editor and runtime.
"""
import base64, copy, json, math, os, uuid
from pathlib import Path
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/overload_sim'
ART=ROOT/'art/resonance-art'
SIDES=['north','south','west','east','up','down']

def write(p,d):
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n',encoding='utf8')

def uid(s): return str(uuid.uuid5(uuid.NAMESPACE_URL,'lightning-tech:resonance-art:'+s))

INK='#2a1847'; SLOT='#512f76'; EDGE='#8560ae'; LILAC='#caa6ef'; ICE='#ffecff'; PINK='#ff5ab8'; ROSE='#a43486'

def rail(width):
    im=Image.new('RGBA',(width,32),LILAC);d=ImageDraw.Draw(im)
    for y,c in enumerate([INK,EDGE,'#fbe5ff','#e7caff',LILAC,LILAC,'#bb93e4','#a778ca',EDGE,ICE,EDGE,SLOT,INK,INK,ROSE,'#ff80c7']):
        for v in [y,31-y]:d.line((0,v,width-1,v),fill=c)
    for end in [0,width-1]:
        sign=1 if end==0 else -1
        for y in [0,31]:
            sy=1 if y==0 else -1
            for i in range(8):
                x=end+i*sign
                d.line((x,y+sy,x,y+(8-i)*sy),fill=SLOT)
                d.point((x,y+(9-i)*sy),fill=ICE)
            for i in range(3):
                x=end+sign*(11+i*4)
                for k in range(4):
                    d.line((x-sign*k,y+sy*(4+k),x+sign*(1-k),y+sy*(4+k)),fill=SLOT)
    if width>48:
        for x in range(31,width,32):
            d.rectangle((x-1,12,x,19),fill=INK)
            d.line((x-1,13,x,13),fill=EDGE)
            d.line((x-1,18,x,18),fill=EDGE)
    return im

def node():
    im=rail(32);d=ImageDraw.Draw(im)
    for r,c in [(15,EDGE),(14,ICE),(13,LILAC),(11,SLOT),(10,INK),(8,ROSE),(7,PINK),(5,INK),(3,PINK),(1,ICE)]:
        cut=r//2
        a,b=15-r,16+r
        d.polygon([(a+cut,a),(b-cut,a),(b,a+cut),(b,b-cut),(b-cut,b),(a+cut,b),(a,b-cut),(a,a+cut)],fill=c)
    return im

def atlas():
    im=Image.new('RGBA',(256,256),SLOT);d=ImageDraw.Draw(im)
    im.paste(rail(160),(0,0));im.paste(rail(64),(160,0))
    im.paste(node(),(0,192))
    for y in [32,64]:
        for i,c in enumerate([INK,EDGE,ICE,LILAC,EDGE,INK,ROSE,PINK,ICE,SLOT,EDGE,INK]):
            d.line((0,y+i,63,y+i),fill=c)
        for x in [0,16,32,48]:
            d.rectangle((x,y+4,x+2,y+9),fill=INK)
            d.rectangle((x,y+5,x+1,y+6),fill=EDGE)
        for i in range(12,32):
            d.line((0,y+i,63,y+i),fill=[EDGE,SLOT,INK,SLOT][i//4%4])
    im.save(A/'textures/block/resonance_shell_atlas.png')
    pane=Image.new('RGBA',(32,32),(207,164,250,33));d=ImageDraw.Draw(pane)
    for i in [0,1]:
        d.rectangle((i,i,31-i,31-i),outline=[(130,79,168,132),(255,189,248,60)][i])
    for x,y in [(3,10),(6,10),(21,28),(24,28)]:
        d.line((x,y,x+6,y-6),fill=(255,215,255,68))
    pane.save(A/'textures/block/resonance_shell_glass.png')
    # Base and cutout strip share a centred 4-pixel channel.
    neon=Image.new('RGBA',(32,32),PINK);d=ImageDraw.Draw(neon)
    d.rectangle((0,8,31,23),fill='#ffdaef')
    neon.save(A/'textures/block/resonance_neon.png')

def box(name,lo,hi,band=0):
    size=[b-a for a,b in zip(lo,hi)]; longest=max(range(3),key=lambda i:size[i]);faces={};ends=[]
    for face,axes in [('north',(0,1)),('south',(0,1)),('west',(2,1)),('east',(2,1)),('up',(0,2)),('down',(0,2))]:
        w,h=[size[a] for a in axes]
        rotation=0
        if h>w: w,h=h,w;rotation=90
        if longest not in axes:ends.append(face)
        start=160 if name.startswith("front lower") and w==32 else 0
        faces[face]={'uv':[start,2*band,start+w*2,2*(band+h)],'rotation':rotation}
    return dict(name=name,**{'from':lo,'to':hi},faces=faces,end_faces=ends)

def chamber():
    boxes=[];panes=[]
    for sx in [-1,1]:
      for sy in [-1,1]:
       for sz in [-1,1]:
        lo=[-56 if s<0 else 40 for s in [sx,sy,sz]]
        boxes.append(box(f'corner {sx} {sy} {sz}',lo,[v+16 for v in lo],96))
    for axis in range(3):
      other=[i for i in range(3) if i!=axis]
      for s in [-1,1]:
       for t in [-1,1]:
        lo=[0,0,0];hi=[0,0,0]
        for i,sg in zip(other,[s,t]):lo[i]=-56 if sg<0 else 40;hi[i]=lo[i]+16
        lo[axis]=-40;hi[axis]=40
        if axis==0 and s==-1 and t==-1:
            left=hi.copy();left[0]=-8;right=lo.copy();right[0]=8
            boxes.extend([box('front lower beam left',lo,left),box('front lower beam right',right,hi)])
        else:boxes.append(box(f'continuous beam {axis} {s} {t}',lo,hi))
    # Ports, like the controller, retain their own baked model. The continuous glass
    # ends exactly at the four sides of the 16-unit port cell on each face.
    for axis in range(3):
      for sign in [-1,1]:
        tang=[i for i in range(3) if i!=axis]
        rects=[(-40,-40,-8,40),(8,-40,40,40),(-8,-40,8,-8),(-8,8,8,40)]
        for i,(u,v,U,V) in enumerate(rects):
            pts=[]
            for a,b in [(u,v),(U,v),(U,V),(u,V)]:
                p=[0]*3;p[axis]=sign*48;p[tang[0]]=a;p[tang[1]]=b;pts.append(p)
            if sign!=(1 if axis%2==0 else -1):pts=pts[::-1]
            # Both Blockbench's mesh material and the runtime layer use NO_CULL.
            panes.append(dict(name=f'window {axis} {sign} {i}',vertices=pts,uv=[[round((p[tang[0]]+40)*.4,3),round((p[tang[1]]+40)*.4,3)] for p in pts],texture='block/resonance_shell_glass',glass=True))
    return dict(texture='block/resonance_shell_atlas',texture_size=[256,256],boxes=boxes,panes=panes)

def texture(ref):
    p=A/'textures'/f'{ref}.png';im=Image.open(p)
    return dict(uuid=uid(ref),name=p.name,folder=p.parent.name,namespace='overload_sim',relative_path=os.path.relpath(p,ART).replace('\\','/'),uv_width=im.width,uv_height=im.height,width=im.width,height=im.height,source='data:image/png;base64,'+base64.b64encode(p.read_bytes()).decode())

def bbproject(name,mesh,path):
    refs=[mesh['texture']]+list(dict.fromkeys(p['texture'] for p in mesh.get('panes',[])))
    refs=list(dict.fromkeys(refs)); textures=[texture(ref) for ref in refs];elements=[]
    for c in mesh.get('boxes',[]):
        cube=copy.deepcopy(c);cube.pop('end_faces',None)
        cube.update(type='cube',uuid=uid(name+c['name']),box_uv=False,origin=[0,0,0],autouv=0)
        for f in cube['faces'].values():f['texture']=0
        elements.append(cube)
    # Use native mesh elements for actual planar or triangular facets, not thin image cards.
    batches={}
    for p in mesh.get('panes',[]):
        key=' '.join(p['name'].split()[:3]) if p['glass'] else 'Cut crystal'
        batches.setdefault(key,[]).append(p)
    for label,panes in batches.items():
        verts={};indices={};faces={}
        for p in panes:
            keys=[];uv={}
            for point,tex in zip(p['vertices'],p['uv']):
                point=tuple(point)
                if point not in indices:indices[point]=str(len(verts));verts[indices[point]]=list(point)
                k=indices[point]
                if k in keys:continue
                keys.append(k);uv[k]=tex
            faces[p['name']]=dict(vertices=keys,uv=uv,texture=refs.index(p['texture']))
        # A mesh's origin is its render-sort centre. Keeping all transparent windows
        # at zero would let the editor sort a front pane ahead of the central crystal.
        origin=[sum(p[i] for p in verts.values())/len(verts) for i in range(3)]
        local={k:[round(v-origin[i],6) for i,v in enumerate(p)] for k,p in verts.items()}
        elements.append(dict(type='mesh',name=label,uuid=uid(name+label),origin=origin,rotation=[0,0,0],vertices=local,faces=faces))
    group=dict(name='Continuous formed shell' if mesh.get('boxes') else 'Cut crystal',uuid=uid(name+'group'),origin=[0,0,0],children=[e['uuid'] for e in elements])
    write(path,dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name=name,resolution=dict(width=mesh['texture_size'][0],height=mesh['texture_size'][1]),elements=elements,outliner=[group],textures=textures))

def physical_project(name,model):
    refs=list(dict.fromkeys(v for v in model['textures'].values() if v.startswith('overload_sim:')))
    textures=[texture(ref.split(':')[1]) for ref in refs];elements=[]
    path=ROOT/f'art/blockbench/{name}.bbmodel'
    for tex in textures:tex['relative_path']=os.path.relpath(ART/tex['relative_path'],path.parent).replace('\\','/')
    for i,c in enumerate(model['elements']):
        e=copy.deepcopy(c);e.update(type='cube',uuid=uid(name+str(i)),box_uv=False,origin=[0,0,0],autouv=0)
        faces={}
        for side,f in e['faces'].items():
            ref=model['textures'][f['texture'][1:]]
            if ref not in refs:continue
            t=textures[refs.index(ref)];f['texture']=refs.index(ref)
            f['uv']=[v*(t['uv_width'] if k%2==0 else t['uv_height'])/16 for k,v in enumerate(f['uv'])];faces[side]=f
        e['faces']=faces;elements.append(e)
    write(path,dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name=name,resolution=dict(width=32,height=32),elements=elements,outliner=[e['uuid'] for e in elements],textures=textures))

def complete_preview():
    path=ART/'resonance_chamber_formed.bbmodel';p=json.loads(path.read_text(encoding='utf8'))
    sources=[(ROOT/'art/blockbench/laser_resonance_chamber.bbmodel',[-8,-56,-56],'Physical controller'),
             (ART/'crystal_idle.bbmodel',[0,0,0],'Animated central crystal reference')]
    for axis in range(3):
        for sign in (-1,1):
            offset=[-8]*3
            offset[axis]+=48*sign
            sources.append((ROOT/'art/blockbench/laser_resonance_port.bbmodel',offset,f'Input cage {axis} {sign}'))
    texture_ids={t['uuid']:i for i,t in enumerate(p['textures'])}
    for source,offset,label in sources:
        data=json.loads(source.read_text(encoding='utf8'));children=[];indices=[]
        for tex in data['textures']:
            if tex['uuid'] not in texture_ids:
                tex['relative_path']=os.path.relpath(source.parent/tex['relative_path'],path.parent).replace(chr(92),'/')
                texture_ids[tex['uuid']]=len(p['textures'])
                p['textures'].append(tex)
            indices.append(texture_ids[tex['uuid']])
        for e in data['elements']:
            e['uuid']=uid(label+e['uuid']);children.append(e['uuid'])
            e['name']=label+' / '+e['name']
            if e['type']=='cube':
                for key in ['from','to']:e[key]=[v+offset[i] for i,v in enumerate(e[key])]
            else:e['vertices']={k:[v+offset[i] for i,v in enumerate(pos)] for k,pos in e['vertices'].items()}
            for f in e['faces'].values():f['texture']=indices[f['texture']]
            p['elements'].append(e)
        p['outliner'].append(dict(name=label,uuid=uid(label),origin=[v+8 for v in offset] if label.startswith('Input cage') else [0,0,0],children=children))
    write(path,p)

def standalone():
    # Twenty cuboids form an all-axis open cage, under the 24-element budget.
    el=[]
    for sx in [0,14]:
     for sy in [0,14]:
      for sz in [0,14]:el.append(box(f'corner {sx} {sy} {sz}',[sx,sy,sz],[sx+2,sy+2,sz+2],96))
    for axis in range(3):
     tang=[i for i in range(3) if i!=axis]
     for a in [0,14]:
      for b in [0,14]:
       lo=[0,0,0];hi=[0,0,0];lo[axis]=2;hi[axis]=14
       for i,v in zip(tang,[a,b]):lo[i]=v;hi[i]=v+2
       el.append(box(f'open input rail {axis} {a} {b}',lo,hi,32 if a==b else 16))
    # Dedicated 32px atlas satisfies existing project texture contracts.
    im=Image.new('RGBA',(32,32),SLOT);d=ImageDraw.Draw(im)
    for x in [0,6,24,30]:
        d.rectangle((x,0,x+1,7),fill=SLOT)
        d.rectangle((x,2,x+1,4),fill=PINK)
    for y,c in enumerate([EDGE,ICE,LILAC,INK,PINK,ICE,ROSE,SLOT]):d.line((8,y,23,y),fill=c)
    im.paste(node().resize((8,8),Image.Resampling.NEAREST),(0,16))
    im.save(A/'textures/block/laser_resonance_port.png')
    model_elements=[]
    for e in el:
        f={s:dict(texture='#all',uv=[0,0,16,4] if 'rail' in e['name'] else [0,8,4,12],rotation=d['rotation']) for s,d in e['faces'].items()}
        model_elements.append(dict(name=e['name'],**{'from':e['from'],'to':e['to']},faces=f))
    write(A/'models/block/laser_resonance_port.json',dict(parent='minecraft:block/block',render_type='minecraft:cutout',ambientocclusion=False,textures=dict(all='overload_sim:block/laser_resonance_port',particle='overload_sim:block/laser_resonance_port'),elements=model_elements))
    frame=rail(32)
    frame.save(A/'textures/block/laser_resonance_frame.png')
    glass=Image.open(A/'textures/block/resonance_shell_glass.png')
    d=ImageDraw.Draw(glass)
    d.rectangle((0,0,31,31),outline=SLOT);d.rectangle((1,1,30,30),outline=LILAC)
    for _ in range(4):
        d=ImageDraw.Draw(glass)
        d.polygon([(0,0),(7,0),(0,7)],fill=EDGE)
        d.line((1,4,4,1),fill=PINK);d.point((2,2),fill=ICE)
        glass=glass.transpose(Image.Transpose.ROTATE_90)
    glass.save(A/'textures/block/laser_resonance_glass.png')
    im=frame.copy();d=ImageDraw.Draw(im)
    for i,c in [(2,SLOT),(3,ICE),(4,EDGE),(5,INK),(6,'#3c205f')]:
        d.rounded_rectangle((i,i,31-i,31-i),radius=4,fill=c)
    for x,y in [(7,15),(11,7),(20,7),(24,15),(11,24),(20,24)]:
        d.line((x,y,16,16),fill=ROSE,width=2)
        d.rectangle((x-1,y-1,x+1,y+1),fill=PINK);d.point((x,y),fill=ICE)
    d.polygon([(15,8),(21,15),(16,23),(10,16)],fill=PINK,outline=INK)
    d.polygon([(15,10),(15,20),(12,16)],fill=ICE)
    d.polygon([(16,21),(20,15),(16,16)],fill=ROSE)
    im.save(A/'textures/block/laser_resonance_chamber.png')
    for kind in ('frame','glass','chamber'):
        name='laser_resonance_'+kind;ref='overload_sim:block/'+name
        textures=dict(all=ref,particle=ref)
        if kind=='chamber':textures['side']='overload_sim:block/laser_resonance_frame'
        faces={s:dict(texture='#side' if kind=='chamber' and s!='north' else '#all',uv=[0,0,16,16],cullface=s) for s in SIDES}
        model=dict(parent='minecraft:block/block',textures=textures,elements=[dict(name=kind,**{'from':[0,0,0],'to':[16,16,16]},faces=faces)])
        if kind=='glass':model['render_type']='minecraft:translucent'
        write(A/f'models/block/{name}.json',model)

def crystals():
    for tier,colors in enumerate([('#ad2e89','#ff51ab','#ff98d7','#fff1fc'),
                                  ('#1856a3','#169fde','#53f6f6','#edffff'),
                                  ('#552eae','#9254ef','#d994ff','#ffeaff')],1):
        name=f'resonance_crystal_t{tier}'
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
        elements=[]
        def slab(label,x,y,w,h,depth,z=16):
            # Coordinates in icon pixels. Sample the corresponding patch on each broad face.
            lo=[x/2,(32-y-h)/2,(z-depth/2)/2];hi=[(x+w)/2,(32-y)/2,(z+depth/2)/2]
            faces={}
            for side in SIDES:
                uv=[x,y,x+w,y+h] if side in ('north','south') else [x,y,x+1,y+1]
                if side=='north':uv=[x+w,y,x,y+h]
                if side in ('up','down'):uv=[x,y,x+w,y+1]
                if side in ('east','west'):
                    if label in ('Prism','Wing') and w>2:
                        uv=[x+1,y,x+w-1,y+h]
                        if side=='east':uv=[x+w-1,y,x+1,y+h]
                    else:
                        uv=[x,y,x+w,y+h]
                faces[side]=dict(texture='#all',uv=[v/2 for v in uv])
            elements.append(dict(name=label+' '+str(len(elements)),**{'from':lo,'to':hi},faces=faces))
        def gem(x,y,steps,label):
            for width,height in steps:
                a,b=x-width,x+width-1
                d.rectangle((a,y,b,y+height-1),fill=INK)
                for px in range(a+1,b):
                    rel=(px-a)/(2*width)
                    shade=2 if rel<.28 else 3 if rel<.39 else 2 if rel<.5 else 1 if rel<.72 else 0
                    d.line((px,y,px,y+height-1),fill=colors[shade])
                if width>3:
                    d.line((x,y,x+width-2,y+min(height-1,2)),fill=colors[2])
                    d.point((a+1,y),fill=ICE)
                if width==1:d.point((x-1,y),fill=colors[3])
                slab(label,a,y,width*2,height,width*2)
                y+=height
        if tier==2:
            for x in [5,27]:gem(x,8,[(1,2),(2,2),(3,7),(2,2),(1,2)],'Wing')
        gem(16,1,[(1,2),(3,2),(5,2),(7,3),(7,6),(6,3),(4,3),(2,2),(1,1)],'Prism')
        # Two nested bevels and high-contrast Roman marks.
        for x,y,w,h,c in [(10,24,12,1,ROSE),(6,25,20,6,INK),(8,31,16,1,EDGE)]:
            d.rectangle((x,y,x+w-1,y+h-1),fill=c);slab('Socket',x,y,w,h,10 if y==25 else 8)
        d.line((7,25,24,25),fill=LILAC)
        for x in [7,23]:d.rectangle((x,27,x+1,29),fill=PINK)
        for i in range(tier):
            x=15-2*(tier-1)+4*i
            d.rectangle((x,26,x+1,29),fill=ICE)
        if tier==3:
            # A floating, stepped orbit in XZ. Front and rear spans clear the prism.
            for x,y,w,h in [(0,11,2,6),(30,11,2,6),(2,10,3,2),(27,10,3,2),(2,17,4,2),(26,17,4,2),(5,8,5,2),(22,8,5,2),(6,19,20,2)]:
                d.rectangle((x,y,x+w-1,y+h-1),fill=ROSE)
                d.line((x,y,x+w-1,y),fill='#ffe28e')
                if x in [0,30]:d.line((x,11,x,16),fill=ICE)
            # Separate UVs keep the painted icon orbit off the rotating prism.
            for e in elements:
                if e['name'].startswith('Prism') and e['from'][1]==5.5:
                    for f in e['faces'].values():
                        f['uv'][1]=9
                        f['uv'][3]=9.5
            for x in [0,30]:slab('Orbit',x,13,2,2,14)
            for z in [8,24]:
                for x in [2,27]:slab('Orbit',x,13,3,2,6,z)
            for z in [5,27]:
                slab('Orbit',5,13,22,2,4,z)
            for e in elements:
                if e['name'].startswith('Orbit'):
                    for side,f in e['faces'].items():
                        f['uv']=[3,9.5,13,10 if side=='up' else 10.5]
        im.save(A/f'textures/item/{name}.png')
        ref='overload_sim:item/'+name
        base=dict(parent='minecraft:block/block',textures=dict(all=ref,particle=ref),elements=elements,
                  display={'fixed':{'rotation':[0,0,0],'scale':[1,1,1]},'ground':{'scale':[.5,.5,.5],'translation':[0,3,0]}})
        icon=dict(parent='minecraft:item/generated',textures={'layer0':ref})
        write(A/f'models/item/{name}.json',dict(loader='neoforge:separate_transforms',gui_light='front',textures={'particle':ref},base=base,perspectives={'gui':icon}))
        physical_project(name,base)
        boxes=copy.deepcopy(elements)
        for box in boxes:
            for key in ['from','to']:box[key]=[round((v-8)*1.8,4) for v in box[key]]
            for face in box['faces'].values():
                del face['texture']
                face['uv']=[v*2 for v in face['uv']]
        write(A/f'resonance_art/crystal_t{tier}.json',dict(texture='item/'+name,texture_size=[32,32],boxes=boxes,panes=[]))
    idle_crystal()

def idle_crystal():
    rings=[(0,14),(6,5),(5,-6),(0,-14)]
    points=[]
    for radius,y in rings:
        points.append([[round(math.cos(i*math.pi/3)*radius,6),y,round(math.sin(i*math.pi/3)*radius,6)] for i in range(6)])
    panes=[]
    for band in range(3):
        for i in range(6):
            j=(i+1)%6
            verts=[points[band][i],points[band+1][i],points[band+1][j],points[band][j]]
            # Correct winding outward, with triangles represented as degenerate quads.
            if band==0:verts=[points[0][i],points[1][i],points[1][j],points[1][j]]
            if band==2:verts=[points[2][i],points[3][i],points[2][j],points[2][j]]
            verts=[verts[2],verts[1],verts[0],verts[0]] if band!=1 else verts[::-1]
            # Palette sampling is deliberate: facets do not stretch the inventory icon.
            u,v=[(13,12),(10,13),(20,14),(17,12),(11,12),(19,13)][(i+band)%6]
            panes.append(dict(name=f'facet {band} {i}',vertices=verts,uv=[[u+.25,v+.25],[u+.75,v+.25],[u+.75,v+.75],[u+.25,v+.75]],texture='item/resonance_crystal_t1',glass=False))
    mesh=dict(texture='item/resonance_crystal_t1',texture_size=[32,32],boxes=[],panes=panes)
    write(A/'resonance_art/crystal_idle.json',mesh)
    bbproject('crystal_idle',mesh,ART/'crystal_idle.bbmodel')

def main():
    ART.mkdir(parents=True,exist_ok=True);atlas();standalone();crystals()
    mesh=chamber();write(A/'resonance_art/chamber.json',mesh)
    bbproject('resonance_chamber_formed',mesh,ART/'resonance_chamber_formed.bbmodel')
    # Existing physical assembly and standalone editable sources are intentionally regenerated
    # without running the recipe/data portion of the old full generator.
    for name in ['laser_resonance_chamber','laser_resonance_frame','laser_resonance_glass','laser_resonance_port']:
        physical_project(name,json.loads((A/f'models/block/{name}.json').read_text()))
    # Assembly data stays physical, keeping 218 unique part names. Editor inspection may
    # separately open the formed art project to see continuous windows and framework.
    assembly=dict(textures={},elements=[])
    parts={name:json.loads((A/f'models/block/{name}.json').read_text()) for name in ['laser_resonance_chamber','laser_resonance_frame','laser_resonance_glass','laser_resonance_port']}
    for x in range(7):
     for y in range(7):
      for z in range(7):
       boundaries=sum(a in (0,6) for a in (x,y,z))
       if not boundaries:continue
       part='laser_resonance_chamber' if (x,y,z)==(3,0,0) else 'laser_resonance_frame' if boundaries>=2 else 'laser_resonance_port' if sum(a==3 for a in (x,y,z))==2 else 'laser_resonance_glass'
       src=parts[part]
       for k,v in src['textures'].items():assembly['textures'][part+'_'+k]=v
       for e in src['elements']:
        e=copy.deepcopy(e);e['name']=f'{part} ({x},{y},{z})';delta=[(x-3)*16,y*16,z*16]
        for k in ['from','to']:e[k]=[v+delta[i] for i,v in enumerate(e[k])]
        for f in e['faces'].values():f['texture']='#'+part+'_'+f['texture'][1:]
        assembly['elements'].append(e)
    physical_project('laser_resonance_chamber_assembly',assembly)
    complete_preview()
    print(f"Wrote seamless art: {len(mesh['boxes'])} boxes, {len(mesh['panes'])} NO_CULL window faces; 3 cut crystals, controller and 20-element all-axis port.")

if __name__=='__main__':main()
