"""Independent resonance recipe, asset, guide and compact-screen checks."""
import base64, hashlib, json
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ASSETS=RES/'assets/overload_sim'
def read(path):return json.loads(path.read_text(encoding='utf8'))
def verify():
    names=['laser_resonance_chamber','laser_resonance_port','laser_resonance_frame','laser_resonance_glass']+[f'resonance_crystal_t{i}' for i in range(1,4)]
    for name in names:
        project=read(ROOT/'art/blockbench'/f'{name}.bbmodel')
        assert project['elements'] and project['textures'] and project['meta']['model_format']=='free',name
        for tex in project['textures']:
            folder='item' if name.startswith('resonance_crystal') else 'block'
            path=ASSETS/'textures'/folder/tex['name']
            assert base64.b64decode(tex['source'].split(',')[1])==path.read_bytes(),f'editable/runtime texture parity: {name}'
            assert Image.open(path).size==(32,32)
        item=read(ASSETS/'models/item'/f'{name}.json')
        if name.startswith('resonance_crystal'):
            assert item['loader']=='neoforge:separate_transforms'
            assert item['perspectives']['gui']==dict(parent='minecraft:item/generated',textures=dict(layer0='overload_sim:item/'+name))
            assert item['base']['elements']
        else:
            assert item['parent']==f'overload_sim:block/{name}'
    for kind in ('frame','glass'):
        name='laser_resonance_'+kind
        recipe=read(RES/f'data/overload_sim/recipe/{name}.json')
        assert recipe['type']=='minecraft:crafting_shaped' and recipe['pattern']==['XXX','XAX','XXX']
        assert recipe['key']=={'X':{'item':'overload_sim:laser_'+kind},'A':{'item':'minecraft:amethyst_shard'}}
        assert recipe['result']==dict(id='overload_sim:'+name,count=8)
        assert read(ASSETS/f'blockstates/{name}.json')['variants']['']['model']=='overload_sim:block/'+name
        assert 'overload_sim:'+name in read(RES/'data/minecraft/tags/block/mineable/pickaxe.json')['values']
        assert 'overload_sim:'+name in json.dumps(read(RES/f'data/overload_sim/loot_table/blocks/{name}.json'))
    enclosure=read(ROOT/'art/blockbench/laser_resonance_chamber_assembly.bbmodel')
    assert len({e['name'] for e in enclosure['elements']})==218,'218 physical enclosure blocks'
    for name,count in [('frame',67),('glass',144),('port',6),('chamber',1)]:
        assert len({e['name'] for e in enclosure['elements'] if e['name'].startswith('laser_resonance_'+name+' ')})==count
    for texture in enclosure['textures']:
        path=(ROOT/'art/blockbench'/texture['relative_path']).resolve()
        assert path.is_relative_to(ROOT) and path.read_bytes()==base64.b64decode(texture['source'].split(',')[1]),'complete enclosure embedded texture parity'
    textures=[(ASSETS/'textures/item'/f'resonance_crystal_t{i}.png').read_bytes() for i in range(1,4)]
    assert len({hashlib.sha256(v).digest() for v in textures})==3,'three distinct tier icons'
    for locale in ['en_us','zh_cn']:
        lang=read(ASSETS/'lang'/f'{locale}.json')
        assert 'block.overload_sim.laser_resonance_chamber' in lang
        for i in range(1,4):assert 'item.overload_sim.resonance_crystal_t'+str(i) in lang
        for status in ['working','replace_parts','unformed','disabled','missing_output','inputs_changed','outputs_full','missing_pair','extra_beam','below_power','ratio_mismatch']:
            assert 'gui.overload_sim.resonance.status.'+status in lang
        guide=ASSETS/'ae2guide'/('_zh_cn/' if locale=='zh_cn' else '')/'laser-resonance.md'
        assert guide.is_file() and 'item_ids:' in guide.read_text(encoding='utf8')
    ingredients=[
        [('overload_sim:transcendent_crystal',8),('minecraft:diamond',16),('minecraft:nether_star',4)],
        [('overload_sim:resonance_crystal_t1',4),('minecraft:netherite_ingot',16),('ae2:singularity',4)],
        [('overload_sim:resonance_crystal_t2',4),('ae2lt:overload_singularity',16),('minecraft:nether_star',8)]]
    for tier in range(1,4):
        name=f'resonance_crystal_t{tier}';r=read(RES/'data/overload_sim/recipe'/f'{name}.json')
        assert r['type']=='overload_sim:laser_resonance' and r['axis_ratios']==[[1],[1,2],[1,2,4]][tier-1]
        assert r['base_power']==['1GFE','4GFE','16GFE'][tier-1] and r['duration_ticks']==[400,600,1200][tier-1]
        assert [(v['ingredient']['item'],v['count']) for v in r['inputs']]==ingredients[tier-1]
        assert r['results']==[dict(id=f'overload_sim:{name}',count=1)]
        f=read(RES/'data/overload_sim/particle_conversion'/f'{name}.json')
        assert f==dict(type='overload_sim:particle_conversion',ingredient=dict(item=f'overload_sim:{name}'),consumable_duration_ticks=100,energy_per_particle=['3072GFE','4096GFE','6144GFE'][tier-1],input_energy_per_batch=['0.25PFE','0.5PFE','1PFE'][tier-1])
    port=read(RES/'data/overload_sim/recipe/laser_resonance_port.json')
    assert port['type']=='minecraft:crafting_shapeless' and port['result']==dict(id='overload_sim:laser_resonance_port',count=1)
    assert {i['item'] for i in port['ingredients']}=={'overload_sim:laser_optical_port','minecraft:hopper'}
    assert sum(e['name'].startswith('laser_resonance_port ') for e in enclosure['elements'])>0
    assembly=read(RES/'data/overload_sim/recipe/laser_resonance_chamber.json')
    assert assembly['type']=='ae2lt:lightning_assembly' and assembly['totalEnergy']==4_000_000 and assembly['lightningCost']==512 and assembly['lightningTier']=='extreme_high_voltage'
    assert [(v['ingredient']['item'],v['count']) for v in assembly['inputs']]==[('overload_sim:high_energy_workstation',1),('overload_sim:laser_deflector_matrix',8),('overload_sim:laser_focus_matrix',4),('overload_sim:transcendent_crystal',16)]
    assert assembly['result']==dict(id='overload_sim:laser_resonance_chamber',count=1)
    style=read(RES/'assets/ae2/screens/overload_sim/resonance.json')
    assert style['generatedBackground']==dict(width=200,height=238)
    assert 238<=480//2 and 200+24<=854//2
    assert style['slots']['PLAYER_HOTBAR']['top']+18<=238
    for path in (RES/'assets/overload_sim/lang').glob('*.json'):read(path)
    for path in (ROOT/'src/main/java/dev/overloadsim/resonance').glob('*.java'):path.read_text(encoding='utf8')
    return dict(assets='8 editable projects including full enclosure and runtime texture byte parity',recipes='3 exact tiers and assembly',fuels='3 exact 100-tick rules',gui='static 200x238 layout fits 854x480 at scale2; window acceptance separate',guides='English and Chinese',passed=True)
if __name__=='__main__':print(json.dumps(verify(),ensure_ascii=False,indent=2))
