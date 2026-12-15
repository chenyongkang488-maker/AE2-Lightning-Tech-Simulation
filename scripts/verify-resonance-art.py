"""Geometry/asset contracts independent of the artwork generator (no Minecraft window needed)."""
import base64, json, math
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT/'src/main/resources/assets/overload_sim'
ART = ROOT/'art/resonance-art'

def read(p): return json.loads(p.read_text(encoding='utf8'))

def verify():
    mesh=read(ASSETS/'resonance_art/chamber.json')
    assert mesh['texture_size']==[256,256] and Image.open(ASSETS/'textures/block/resonance_shell_atlas.png').size==(256,256)
    assert Image.open(ASSETS/'textures/block/resonance_neon.png').size==(32,32)
    boxes=mesh['boxes']; panes=mesh['panes']
    assert len(boxes)==21 and all('collar' not in b['name'] for b in boxes)
    assert len(boxes)<=100 and sum(len(b['faces']) for b in boxes)+len(panes)<=600
    assert len(panes)==24, 'six windows, four hole-trimmed pieces, shader draws both sides'
    assert len({tuple(sorted(tuple(p) for p in pane['vertices'])) for pane in panes})==24, 'no coplanar duplicate transparent faces'
    glass=Image.open(ASSETS/'textures/block/resonance_shell_glass.png').convert('RGBA')
    assert glass.getchannel('A').getextrema()[0]>=26, 'Minecraft entity_translucent discards alpha below 0.1'
    for box in boxes:
        assert all(-56<=v<=56 for v in box['from']+box['to']), box['name']
        assert all(a<b for a,b in zip(box['from'],box['to']))
    # Sample the whole physical laser tunnel, not just its centre point on the front plane.
    for axis in range(3):
        for sign in [-1,1]:
            for depth in [40,44,48,52,55.99]:
                for u in [-5,0,5]:
                    for v in [-5,0,5]:
                        point=[u,v];point.insert(axis,sign*depth)
                        assert not any(all(a-1e-6<=p<=b+1e-6 for p,a,b in zip(point,c['from'],c['to'])) for c in boxes), ('blocked laser aperture',point)
    # Whole long members exist rather than seven decorative single-block segments.
    assert sum(max(b-a for a,b in zip(c['from'],c['to']))>=80 for c in boxes)>=10
    assert sum(c['name'].startswith('corner') for c in boxes)==8
    for pane in panes:
        assert len(pane['vertices'])==4
        assert max(abs(v) for p in pane['vertices'] for v in p)<=48
    # Exactly matched editor primitives and generated runtime coordinates.
    project=read(ART/'resonance_chamber_formed.bbmodel')
    editor={e['name']:e for e in project['elements']}
    for cube in boxes:
        assert editor[cube['name']]['from']==cube['from'] and editor[cube['name']]['to']==cube['to']
        for face,data in cube['faces'].items():
            assert editor[cube['name']]['faces'][face]['uv']==data['uv']
    for tex in project['textures']:
        p=ASSETS/'textures'/tex['folder']/tex['name']
        assert base64.b64decode(tex['source'].split(',')[1])==p.read_bytes()
    # Each fitted editor port must use the exact same rail geometry and texture as the placed block.
    standalone=read(ROOT/'art/blockbench/laser_resonance_port.bbmodel')
    assert len(standalone['elements'])==20
    assert len({t['uuid'] for t in project['textures']})==len(project['textures'])
    assert len({c['uuid'] for c in project['elements']})==len(project['elements'])
    for axis in range(3):
        for sign in (-1,1):
            label=f'Input cage {axis} {sign}'
            offset=[-8]*3
            offset[axis]+=48*sign
            group=next(g for g in project['outliner'] if g['name']==label)
            assert len(group['children'])==20
            for element in standalone['elements']:
                fitted=editor[label+' / '+element['name']]
                assert fitted['uuid'] in group['children']
                for edge in ('from','to'):
                    assert fitted[edge]==[a+b for a,b in zip(element[edge],offset)]
                for side,face in element['faces'].items():
                    actual=fitted['faces'][side]
                    assert actual['uv']==face['uv'] and actual['rotation']==face['rotation']
                    assert project['textures'][actual['texture']]['uuid']==standalone['textures'][face['texture']]['uuid']
                assert any(element['to'][i]<=2 or element['from'][i]>=14 for i in range(3) if i!=axis)
    for pane in panes:
        window=editor[' '.join(pane['name'].split()[:3])]
        face=window['faces'][pane['name']]
        actual={tuple(round(window['vertices'][k][i]+window['origin'][i],6) for i in range(3)) for k in face['vertices']}
        assert actual=={tuple(v) for v in pane['vertices']}, 'editable window coordinates must match runtime'
    # Runtime texture UVs stay inside the actual pixel atlas, and long strips retain scale.
    for cube in boxes:
        for face,data in cube['faces'].items():
            assert all(0<=v<=256 for v in data['uv'])
            if max(b-a for a,b in zip(cube['from'],cube['to']))>=80:
                assert max(abs(data['uv'][2]-data['uv'][0]),abs(data['uv'][3]-data['uv'][1]))>=160 or face in cube['end_faces']
    for axis in range(3):
        for sign in (-1,1):
            # Pixel-to-world correspondence stays continuous where quadrants touch.
            window=[pane for pane in panes if pane['name'].startswith(f'window {axis} {sign} ')]
            assert len(window)==4
            area=0
            for pane in window:
                for point,uv in zip(pane['vertices'],pane['uv']):
                    assert point[axis]==sign*48
                    assert uv==[round((v+40)*.4,3) for k,v in enumerate(point) if k!=axis]
                area+=math.prod(max(c)-min(c) for i,c in enumerate(zip(*pane['vertices'])) if i!=axis)
                bounds=[(min(c),max(c)) for i,c in enumerate(zip(*pane['vertices'])) if i!=axis]
                assert any(hi<=-8 or lo>=8 for lo,hi in bounds)
            assert area==80*80-16*16
    assert len(read(ASSETS/'resonance_art/crystal_idle.json')['panes'])==18
    for tier in [1,2,3]:
        gem=read(ASSETS/f'resonance_art/crystal_t{tier}.json')
        bb=read(ROOT/f'art/blockbench/resonance_crystal_t{tier}.bbmodel')
        item=read(ASSETS/f'models/item/resonance_crystal_t{tier}.json')
        parts=item['base']['elements']
        assert 8<=len(parts)<=40 and len(gem['boxes'])==len(parts)==len(bb['elements'])
        assert max(c['to'][2]-c['from'][2] for c in parts)>=7
        assert any(e['name'].startswith('Wing') for e in parts)==(tier==2)
        assert any(e['name'].startswith('Orbit') for e in parts)==(tier==3)
        if tier==3:
            orbit=[p for p in parts if p['name'].startswith('Orbit')]
            def touches(p,q):
                overlaps=[min(a,b)-max(c,d) for a,b,c,d in zip(p['to'],q['to'],p['from'],q['from'])]
                return min(overlaps)==0 and sum(x>0 for x in overlaps)==2
            assert all(sum(touches(a,b) for b in orbit)==2 for a in orbit), 'orbit must close at both ends'
        for model,editor,formed in zip(parts,bb['elements'],gem['boxes']):
            for edge in ('from','to'):
                assert model[edge]==editor[edge]
                assert [round((v-8)*1.8,4) for v in model[edge]]==formed[edge]
            for side,f in model['faces'].items():
                assert [v*2 for v in f['uv']]==editor['faces'][side]['uv']==formed['faces'][side]['uv']
                assert all(0<=v<=16 for v in f['uv'])
        assert Image.open(ASSETS/f'textures/item/resonance_crystal_t{tier}.png').size==(32,32)
    port=read(ASSETS/'models/block/laser_resonance_port.json')
    assert len(port['elements'])<=24
    assert len(read(ROOT/'art/blockbench/laser_resonance_chamber_assembly.bbmodel')['elements'])>218
    return {'passed':True,'baked_input_ports':6,'elements_per_port':20,'shell_boxes':len(boxes),'shell_quads':sum(len(b['faces']) for b in boxes),'glass_quads':len(panes),'triangles':2*(sum(len(b['faces']) for b in boxes)+len(panes)),'six_aperture_tunnels':'clear','editor_runtime_parity':'exact'}

if __name__=='__main__': print(json.dumps(verify(),ensure_ascii=False,indent=2))
