"""Author the chamber's gameplay resources, then regenerate the same editable and in-game models."""
import json, runpy
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ASSETS=RES/'assets/overload_sim'

def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8',newline='\n')

tag=RES/'data/minecraft/tags/block/mineable/pickaxe.json'
data=json.loads(tag.read_text(encoding='utf8'))
for kind in ('chamber','frame','glass','port'):
    name='laser_resonance_'+kind
    if f'overload_sim:{name}' not in data['values']:data['values'].append(f'overload_sim:{name}')
    variant=dict(model=f'overload_sim:block/{name}')
    variants={f'facing={face}':dict(**variant,y=turn*90) for turn,face in enumerate(['north','east','south','west'])} if kind=='chamber' else {'':variant}
    write(ASSETS/'blockstates'/f'{name}.json',dict(variants=variants))
    write(ASSETS/'models/item'/f'{name}.json',dict(parent=f'overload_sim:block/{name}'))
    write(RES/'data/overload_sim/loot_table/blocks'/f'{name}.json',dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=f'overload_sim:{name}')],conditions=[dict(condition='minecraft:survives_explosion')])]))
    if kind in ('frame','glass'):
        write(RES/'data/overload_sim/recipe'/f'{name}.json',dict(type='minecraft:crafting_shaped',pattern=['XXX','XAX','XXX'],key={'X':dict(item='overload_sim:laser_'+kind),'A':dict(item='minecraft:amethyst_shard')},result=dict(id='overload_sim:'+name,count=8)))
    elif kind=='port':
        write(RES/'data/overload_sim/recipe'/f'{name}.json',dict(type='minecraft:crafting_shapeless',ingredients=[dict(item='overload_sim:laser_optical_port'),dict(item='minecraft:hopper')],result=dict(id=f'overload_sim:{name}',count=1)))
write(tag,data)
for tier in (1,2,3):
    name=f'resonance_crystal_t{tier}'
    write(RES/'data/overload_sim/particle_conversion'/f'{name}.json',dict(type='overload_sim:particle_conversion',ingredient=dict(item=f'overload_sim:{name}'),consumable_duration_ticks=100,energy_per_particle=f'{[3072,4096,6144][tier-1]}GFE',input_energy_per_batch=f'{["0.25","0.5","1"][tier-1]}PFE'))
    ingredients=[('overload_sim:transcendent_crystal',8),('minecraft:diamond',16),('minecraft:nether_star',4)] if tier==1 else [('overload_sim:resonance_crystal_t1',4),('minecraft:netherite_ingot',16),('ae2:singularity',4)] if tier==2 else [('overload_sim:resonance_crystal_t2',4),('ae2lt:overload_singularity',16),('minecraft:nether_star',8)]
    write(RES/'data/overload_sim/recipe'/f'{name}.json',dict(type='overload_sim:laser_resonance',inputs=[dict(ingredient=dict(item=item),count=count) for item,count in ingredients],results=[dict(id=f'overload_sim:{name}',count=1)],axis_ratios=[[1],[1,2],[1,2,4]][tier-1],base_power=['1GFE','4GFE','16GFE'][tier-1],duration_ticks=[400,600,1200][tier-1]))

runpy.run_path(str(ROOT/'scripts/generate-resonance-art.py'),run_name='__main__')
