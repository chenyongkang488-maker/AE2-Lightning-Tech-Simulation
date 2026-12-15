package dev.overloadsim.gametest;

import dev.overloadsim.ModContent;
import dev.overloadsim.resonance.*;
import dev.overloadsim.laser.*;
import dev.overloadsim.api.LaserExtensions;
import com.moakiee.ae2lt.machine.overloadfactory.recipe.OverloadProcessingIngredient;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("overload_sim")
@PrefixGameTestTemplate(false)
public class ResonanceGameTests {
    public static ResonanceChamberBlockEntity build(GameTestHelper h,Direction facing){
        return build(h,h.absolutePos(new BlockPos(12,2,12)),facing);
    }
    public static ResonanceChamberBlockEntity build(GameTestHelper h,BlockPos pos,Direction facing){
        ResonanceStructure.template(pos,facing).forEach((p,s)->h.getLevel().setBlockAndUpdate(p,s));
        var host=(ResonanceChamberBlockEntity)h.getLevel().getBlockEntity(pos);host.checkStructure();h.assertTrue(host.formed(),"resonance fixture forms");return host;
    }
    private static LaserExtensions.TargetContext context(GameTestHelper h,ResonanceChamberBlockEntity host,Direction side,long power,BlockPos source,UUID id){return new LaserExtensions.TargetContext(h.getLevel(),host.port(side),side.getOpposite(),power,h.getLevel().getGameTime(),source,id);}
    static void light(GameTestHelper h,ResonanceChamberBlockEntity host,long... powers){
        var hook=LaserExtensions.target(ModContent.id("laser_resonance_port"));
        for(var side:Direction.values())if(powers[side.ordinal()]>0)h.assertTrue(hook.accept(context(h,host,side,powers[side.ordinal()],host.getBlockPos().below(10),host.identity())),"shared hook accepts exact inward port "+side);
    }
    static void next(GameTestHelper h,ResonanceChamberBlockEntity host){((net.minecraft.world.level.storage.ServerLevelData)h.getLevel().getLevelData()).setGameTime(h.getLevel().getGameTime()+1);host.tick();}
    static ResonanceRecipe recipe(int duration,boolean fluid,int... ratios){return new ResonanceRecipe(List.of(new OverloadProcessingIngredient(Ingredient.of(Items.IRON_INGOT),2)),List.of(new ItemStack(Items.GOLD_INGOT,3)),fluid?new FluidStack(Fluids.WATER,1000):FluidStack.EMPTY,fluid?new FluidStack(Fluids.LAVA,500):FluidStack.EMPTY,Arrays.stream(ratios).boxed().toList(),100,duration,5,8,10000);}
    static void fixture(GameTestHelper h,ResonanceRecipe recipe,Runnable action){
        var manager=h.getLevel().getRecipeManager();var original=List.copyOf(manager.getRecipes());long time=h.getLevel().getGameTime();
        var all=new ArrayList<RecipeHolder<?>>(original);all.add(new RecipeHolder<>(ModContent.id("resonance_test/fixed"),recipe));manager.replaceRecipes(all);
        try{action.run();}finally{manager.replaceRecipes(original);((net.minecraft.world.level.storage.ServerLevelData)h.getLevel().getLevelData()).setGameTime(time);}
    }
    @GameTest(template="empty")
    public static void resonanceControllerAndAllCrystalTiersRegistered(GameTestHelper h){
        h.assertTrue(BuiltInRegistries.BLOCK.getOptional(ModContent.id("laser_resonance_chamber")).isPresent(),"resonance controller is registered");
        for(int tier=1;tier<=3;tier++)h.assertTrue(BuiltInRegistries.ITEM.getOptional(ModContent.id("resonance_crystal_t"+tier)).isPresent(),"crystal tier "+tier);
        h.succeed();
    }
    @GameTest(template="laser_empty") public static void portsRequireRealInwardNormalsAndStayIndependent(GameTestHelper h){
        var host=build(h,Direction.EAST);var hook=LaserExtensions.target(ModContent.id("laser_resonance_port"));var source=host.getBlockPos().below();var id=UUID.randomUUID();
        for(var face:Direction.values()){
            h.assertTrue(hook.accept(context(h,host,face,100+face.ordinal(),source,id)),"every face accepts inward normal");
            h.assertTrue(!hook.accept(new LaserExtensions.TargetContext(h.getLevel(),host.port(face),face,999,h.getLevel().getGameTime(),source,id)),"inside/outward rejected");
        }
        h.assertTrue(!hook.accept(new LaserExtensions.TargetContext(h.getLevel(),host.getBlockPos(),Direction.NORTH,999,h.getLevel().getGameTime(),source,id)),"controller is never a laser port");
        var second=UUID.randomUUID();hook.accept(context(h,host,Direction.UP,90,source,second));
        h.assertTrue(host.powers()[1]==101,"same port sources use maximum, not sum");
        hook.refreshLease(context(h,host,Direction.UP,50,source,id));h.assertTrue(host.powers()[1]==90,"reduced lease can fall below another source");
        hook.deactivate(context(h,host,Direction.UP,90,source,second));h.assertTrue(host.powers()[1]==50&&host.powers()[0]==100,"withdrawal isolates exact port and UUID");
        host.setInput(Direction.UP,false);h.assertTrue(host.powers()[1]==0&&!hook.accept(context(h,host,Direction.UP,999,source,id)),"closed port clears and rejects");
        var saved=host.saveMachine(h.getLevel().registryAccess());host.loadMachine(saved,h.getLevel().registryAccess());host.checkStructure();
        h.assertTrue(host.inputMask()==61&&host.currentPower()==0,"port choices survive; live light never persists");host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void twoFourAndSixBeamPermutationsAdvanceOnlyOncePerTick(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),20,false);
        for(var ratios:new int[][]{{1},{1,2},{1,2,4}})fixture(h,recipe(8,false,ratios),()->{
            ((net.minecraft.world.level.storage.ServerLevelData)h.getLevel().getLevelData()).setGameTime(h.getLevel().getGameTime()+ratios.length*2);
            host.cancelBatch();host.setEnabled(true);host.loadMachine(host.saveMachine(h.getLevel().registryAccess()),h.getLevel().registryAccess());host.checkStructure();
            long[] powers=ratios.length==1?new long[]{100,100,0,0,0,0}:ratios.length==2?new long[]{200,200,0,0,100,100}:new long[]{400,400,100,100,200,200};
            light(h,host,powers);next(h,host);h.assertTrue(host.progress()==1&&host.batch()!=null,"valid 2/4/6 beams pin batch");host.tick();h.assertTrue(host.progress()==1,"duplicate tick never advances");
            host.cancelBatch();h.assertTrue(host.inputs().count(0)==20&&host.outputs().empty(),"cancel unlocks without debiting");
        });host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void lockedExcessCancellationAndPausedStructureResume(GameTestHelper h){
        var host=build(h,Direction.SOUTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),5,false);
        fixture(h,recipe(4,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);
            h.assertTrue(host.inputs().extract(0,64,false).getCount()==3&&host.inputs().count(0)==2,"only excess above locked two can be withdrawn");
            host.setInput(Direction.UP,false);next(h,host);h.assertTrue(host.progress()==1&&host.inputs().count(0)==2,"missing light pauses pinned transaction");host.setInput(Direction.UP,true);
            var corner=ResonanceStructure.position(host.getBlockPos(),host.facing(),0,0,0);var state=h.getLevel().getBlockState(corner);h.getLevel().setBlockAndUpdate(corner,Blocks.AIR.defaultBlockState());host.checkStructure();
            h.assertTrue(host.batch()!=null&&host.progress()==1&&!host.formed(),"structure invalidation retains snapshot and progress");
            h.getLevel().setBlockAndUpdate(corner,state);host.checkStructure();light(h,host,100,100,0,0,0,0);next(h,host);h.assertTrue(host.progress()==2,"rebuilt structure resumes");
            host.cancelBatch();h.assertTrue(host.batch()==null&&host.inputs().extract(0,64,false).getCount()==2&&!host.enabled(),"cancel unlocks and stops before any new reservation");
        });h.succeed();
    }
    @GameTest(template="laser_empty") public static void fixedPointSnapshotSurvivesReloadRecipeRemovalAndBlockedOutput(GameTestHelper h){
        var host=build(h,Direction.WEST);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),4,false);
        fixture(h,recipe(4,false,1),()->{
            light(h,host,150,150,0,0,0,0);next(h,host);h.assertTrue(host.batch().work==1500,"fractional fixed progress");
            var snapshot=host.saveMachine(h.getLevel().registryAccess());host.loadMachine(snapshot,h.getLevel().registryAccess());host.checkStructure();next(h,host);h.assertTrue(host.batch().work==1500&&host.currentPower()==0,"save keeps fraction but light must be renewed");
            h.getLevel().getRecipeManager().replaceRecipes(List.of());
            for(int slot=0;slot<9;slot++)host.outputs().insert(slot,new ItemStack(Items.GOLD_INGOT),1_000_000,false);
            light(h,host,150,150,0,0,0,0);next(h,host);h.assertTrue(host.batch().work==1500&&host.status().equals("outputs_full"),"full output pauses without debit");
            host.outputs().debit(0,3);next(h,host);h.assertTrue(host.batch().work==3000,"removed recipe cannot replace pinned parameters");
            next(h,host);h.assertTrue(host.batch()==null&&host.progress()==0&&host.inputs().count(0)==2&&host.outputs().count(0)==1_000_000,"one atomic batch, no fractional carry");
        });host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void fluidComponentsReserveAndCommitTogether(GameTestHelper h){
        var host=build(h,Direction.NORTH);var water=new FluidStack(Fluids.WATER,2000);water.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("resonant water"));
        host.manualFluidHandler(false).fill(water,IFluidHandler.FluidAction.EXECUTE);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),2,false);
        var r=new ResonanceRecipe(recipe(2,true,1).inputs(),recipe(2,true,1).results(),water.copyWithAmount(1000),new FluidStack(Fluids.LAVA,500),List.of(1),100,2,5,8,1000);
        fixture(h,r,()->{light(h,host,100,100,0,0,0,0);next(h,host);
            h.assertTrue(host.manualFluidHandler(false).drain(2000,IFluidHandler.FluidAction.EXECUTE).getAmount()==1000&&host.fluidInput().getAmount()==1000,"reserved component-bearing fluid cannot leave");
            next(h,host);h.assertTrue(host.inputs().empty()&&host.fluidInput().isEmpty()&&host.fluidOutput().getAmount()==500&&host.outputs().count(0)==3,"item/fluid transaction settles once");
        });host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void interferenceLeaseExpiryAndUnloadRequireFreshLight(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),2,false);
        fixture(h,recipe(100,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);var hook=LaserExtensions.target(ModContent.id("laser_resonance_port"));
            light(h,host,100,100,100,100,0,0);next(h,host);h.assertTrue(host.status().equals("extra_beam")&&host.progress()==1,"additional axis is interference");
            for(var face:List.of(Direction.NORTH,Direction.SOUTH))hook.deactivate(context(h,host,face,100,host.getBlockPos().below(10),host.identity()));
            next(h,host);h.assertTrue(host.progress()==2,"removing only extra ports resumes");
            ((net.minecraft.world.level.storage.ServerLevelData)h.getLevel().getLevelData()).setGameTime(h.getLevel().getGameTime()+22);host.tick();h.assertTrue(host.currentPower()==0&&host.progress()==2,"22-tick lease expires");
            light(h,host,100,100,0,0,0,0);var saved=host.saveMachine(h.getLevel().registryAccess());host.onChunkUnloaded();h.getLevel().removeBlockEntity(host.getBlockPos());
            var restored=new ResonanceChamberBlockEntity(host.getBlockPos(),host.getBlockState());h.getLevel().setBlockEntity(restored);restored.loadMachine(saved,h.getLevel().registryAccess());restored.checkStructure();next(h,restored);
            h.assertTrue(restored.currentPower()==0&&restored.batch()!=null&&restored.progress()==2,"unload clears receipts and preserves batch");restored.setEnabled(false);
        });host.setEnabled(false);h.succeed();
    }
    /** Exercise the shipped recipes, dedicated port hooks and output capability together. */
    @GameTest(template = "laser_empty")
    public static void defaultTiersConsumeOnceThroughDedicatedPorts(GameTestHelper h) {
        var host = build(h, Direction.WEST);
        var level = h.getLevel();
        var clock = (net.minecraft.world.level.storage.ServerLevelData) level.getLevelData();
        long start = level.getGameTime();
        var hook = LaserExtensions.target(ModContent.id("laser_resonance_port"));
        var handler = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK;
        var output = level.getCapability(handler, host.getBlockPos(), Direction.WEST);
        h.assertTrue(output != null, "controller exposes item output");
        var faces = List.of(Direction.UP, Direction.NORTH, Direction.DOWN);
        var axes = List.of(Direction.UP, Direction.EAST, Direction.NORTH);
        String[][] ingredients = {
                {"overload_sim:transcendent_crystal", "minecraft:diamond", "minecraft:nether_star"},
                {"overload_sim:resonance_crystal_t1", "minecraft:netherite_ingot", "ae2:singularity"},
                {"overload_sim:resonance_crystal_t2", "ae2lt:overload_singularity", "minecraft:nether_star"}
        };
        int[][] amounts = {{8, 16, 4}, {4, 16, 4}, {4, 16, 8}};
        long[] bases = {1_000_000_000L, 4_000_000_000L, 16_000_000_000L};
        int[] ticks = {50, 75, 150};
        try {
            for (int tier = 0; tier < 3; tier++) {
                for (int i = 0; i < faces.size(); i++) {
                    var face = faces.get(i);
                    var port = level.getCapability(handler, host.port(face), face);
                    var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(ingredients[tier][i])).orElseThrow();
                    var stack = new ItemStack(item, amounts[tier][i]);
                    h.assertTrue(port != null && port.insertItem(0, stack, false).isEmpty(), "port accepts " + item);
                }
                for (int tick = 0; tick < ticks[tier]; tick++) {
                    if (tick % 20 == 0) {
                        for (int axis = 0; axis <= tier; axis++) {
                            var first = axes.get(axis);
                            for (var side : List.of(first, first.getOpposite())) {
                                long power = bases[tier] * 8L * (1L << axis);
                                var source = host.port(side).relative(side, 8);
                                h.assertTrue(hook.accept(context(h, host, side, power, source, host.identity())),
                                        "dedicated port accepts " + side);
                            }
                        }
                    }
                    next(h, host);
                    host.tick();
                    if (tick + 1 < ticks[tier]) {
                        h.assertTrue(host.progress() == (tick + 1) * 8 && output.getStackInSlot(0).isEmpty(),
                                "tier " + (tier + 1) + " advances exactly once without early output");
                        for (int i = 0; i < faces.size(); i++) {
                            int slot = host.portSlot(host.port(faces.get(i)));
                            h.assertTrue(host.inputs().count(slot) == amounts[tier][i], "materials stay until commit");
                        }
                    }
                }
                var product = output.extractItem(0, 64, false);
                var expected = ModContent.id("resonance_crystal_t" + (tier + 1));
                h.assertTrue(product.getCount() == 1 && BuiltInRegistries.ITEM.getKey(product.getItem()).equals(expected),
                        "one " + expected + " at the exact completion tick");
                h.assertTrue(host.batch() == null && host.progress() == 0, "no progress carried over");
                for (int i = 0; i < host.inputs().size(); i++) {
                    h.assertTrue(host.inputs().count(i) == 0, "all inputs debited once");
                }
                for (int i = 0; i < output.getSlots(); i++) {
                    h.assertTrue(output.getStackInSlot(i).isEmpty(), "no duplicate output");
                }
            }
        } finally {
            host.setEnabled(false);
            clock.setGameTime(start);
        }
        h.succeed();
    }

    @GameTest(template="empty") public static void defaultRecipesAndAssemblyAreExactAndNetworkSerializable(GameTestHelper h){
        for(int tier=1;tier<=3;tier++){
            var r=(ResonanceRecipe)h.getLevel().getRecipeManager().byKey(ModContent.id("resonance_crystal_t"+tier)).orElseThrow().value();
            h.assertTrue(r.axisRatios().size()==tier&&r.basePower()==new long[]{1_000_000_000L,4_000_000_000L,16_000_000_000L}[tier-1]&&r.durationTicks()==new int[]{400,600,1200}[tier-1],"default tier optical parameters");
            var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());try{var codec=new ResonanceRecipe.Serializer().streamCodec();codec.encode(b,r);var decoded=codec.decode(b);h.assertTrue(decoded.axisRatios().equals(r.axisRatios())&&decoded.inputs().getFirst().count()==r.inputs().getFirst().count(),"recipe packet preserves counted input and ratios");}finally{b.release();}
        }
        var r=(com.moakiee.ae2lt.machine.lightningassembly.recipe.LightningAssemblyRecipe)h.getLevel().getRecipeManager().byKey(ModContent.id("laser_resonance_chamber")).orElseThrow().value();
        h.assertTrue(r.totalEnergy()==4_000_000&&r.lightningCost()==512&&r.getResultStack().is(ResonanceContent.CONTROLLER_ITEM.get()),"assembly exact result and fees");h.succeed();
    }
    @GameTest(template="laser_pedestal_empty") public static void sixPaidRealSourcesReachTheirPortsAndWithdrawIndependently(GameTestHelper h){
        var host=build(h,h.absolutePos(new BlockPos(14,12,14)),Direction.NORTH);var sources=new ArrayList<LaserMachineBlockEntity>();
        try{
            for(var side:Direction.values()){
                var source=LaserMachineGameTests.build(h,host.port(side).relative(side,8),LaserKind.EMITTER,side);
                source.checkStructure();h.assertTrue(source.formed(),"six-direction source forms "+side);source.energy().load(1_000_000);sources.add(source);
            }
            for(var source:sources)LaserNetwork.processEmitter(source);
            for(var side:Direction.values())h.assertTrue(host.powers()[side.ordinal()]==100_000,"paid real normal reaches "+side);
            for(var source:sources)h.assertTrue(source.energy().stored()==900_000,"one source payment per beam");
            sources.get(1).setEnabled(false);h.assertTrue(host.powers()[1]==0&&host.powers()[0]==100_000&&host.powers()[2]==100_000,"stopping one real source revokes only its port");
            host.setInput(Direction.NORTH,false);h.assertTrue(host.powers()[2]==0&&sources.get(2).energy().stored()==900_000,"closing port never refunds already paid source");
        }finally{sources.forEach(s->s.setEnabled(false));host.setEnabled(false);}h.succeed();
    }
    @GameTest(template="laser_empty") public static void missingOutputSurvivesSaveWithoutDroppingReservations(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),4,false);
        fixture(h,recipe(10,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);var data=host.saveMachine(h.getLevel().registryAccess());
            data.getCompound("Batch").getList("Results",net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).putString("id","missing_mod:missing_result");
            host.loadMachine(data,h.getLevel().registryAccess());host.checkStructure();light(h,host,100,100,0,0,0,0);next(h,host);
            h.assertTrue(host.status().equals("missing_output")&&host.inputs().count(0)==4&&host.outputs().empty(),"missing registry output pauses without resources moving");
            h.assertTrue(host.saveMachine(h.getLevel().registryAccess()).getCompound("Batch").getList("Results",10).getCompound(0).getString("id").equals("missing_mod:missing_result"),"raw missing output snapshot survives another save");
            host.cancelBatch();h.assertTrue(host.inputs().extract(0,64,false).getCount()==4,"cancel releases reservations even for missing result");
        });h.succeed();
    }
    @GameTest(template="laser_empty") public static void reservedMaterialComponentsAndPackedControllerAreStable(GameTestHelper h){
        var host=build(h,Direction.NORTH);var named=new ItemStack(Items.IRON_INGOT);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("resonance sample"));host.inputs().insert(0,named,5,false);
        fixture(h,recipe(10,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);var saved=host.saveMachine(h.getLevel().registryAccess());
            host.loadMachine(saved,h.getLevel().registryAccess());host.checkStructure();
            h.assertTrue(ItemStack.isSameItemSameComponents(host.inputs().prototype(0),named)&&host.batch().work==1000,"component prototype and fixed progress round trip");
            var params=new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,host.getBlockPos().getCenter()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL,ItemStack.EMPTY).withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY,host);
            var drops=host.getBlockState().getDrops(params);var item=drops.stream().filter(s->s.is(ResonanceContent.CONTROLLER_ITEM.get())).findFirst().orElseThrow();
            var packed=item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getCompound("Resonance");
            h.assertTrue(packed.getCompound("Batch").getInt("Work")==1000&&!packed.contains("Powers"),"packed controller carries pinned batch and excludes live light");
        });host.cancelBatch();h.succeed();
    }
    @GameTest(template="laser_empty") public static void allHorizontalFacingsAndWholeEnvelopeOwnershipAreExact(GameTestHelper h){
        for(var face:Direction.Plane.HORIZONTAL){var host=build(h,face);var cells=host.template();
            h.assertTrue(cells.size()==343&&cells.values().stream().filter(s->s.is(ResonanceContent.PORT.get())).count()==6,"entire envelope and six real ports");
            for(var side:Direction.values())h.assertTrue(h.getLevel().getBlockState(host.port(side)).is(ResonanceContent.PORT.get()),"world-normal ports follow rotated template");
            h.assertTrue(ResonanceStructureIndex.occupiedByOther(h.getLevel(),host.center(),null),"even empty center is claimed");
            h.assertTrue(dev.overloadsim.workstation.WorkstationStructure.template(host.getBlockPos(),face).keySet().stream().anyMatch(p->ResonanceStructureIndex.occupiedByOther(h.getLevel(),p,null)),"old workstation envelope is protected from overlap");
            for(var pos:cells.keySet())h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }h.succeed();
    }
    private static LaserMachineBlockEntity matrix(GameTestHelper h,BlockPos center,Direction input,Direction... outputs){
        var m=LaserMachineGameTests.build(h,center.below(3),LaserKind.DEFLECTOR,Direction.NORTH);
        for(var side:Direction.Plane.HORIZONTAL)m.setSideMode(side,LaserMachineBlockEntity.SIDE_OFF);
        m.setSideMode(input,LaserMachineBlockEntity.SIDE_INPUT);for(var out:outputs)m.setSideMode(out,LaserMachineBlockEntity.SIDE_OUTPUT);m.checkStructure();h.assertTrue(m.formed(),"split route matrix forms");return m;
    }
    @GameTest(template="laser_deflector_empty") public static void samePaidSourceSplitsAndRejoinsAtOpposingChamberPorts(GameTestHelper h){
        var host=build(h,h.absolutePos(new BlockPos(20,9,15)),Direction.NORTH);var c=host.center();var nodes=new ArrayList<LaserMachineBlockEntity>();
        var split=matrix(h,c.west(10),Direction.WEST,Direction.NORTH,Direction.SOUTH);nodes.add(split);
        nodes.add(matrix(h,c.west(10).north(10),Direction.SOUTH,Direction.EAST));nodes.add(matrix(h,c.north(10),Direction.WEST,Direction.SOUTH));
        nodes.add(matrix(h,c.west(10).south(10),Direction.NORTH,Direction.EAST));nodes.add(matrix(h,c.south(10),Direction.WEST,Direction.NORTH));
        var source=LaserMachineGameTests.build(h,c.west(19),LaserKind.EMITTER,Direction.WEST);source.checkStructure();source.energy().load(1_000_000);h.assertTrue(source.formed(),"common paid root forms");
        try{LaserNetwork.processEmitter(source);
            h.assertTrue(host.powers()[Direction.NORTH.ordinal()]==50_000&&host.powers()[Direction.SOUTH.ordinal()]==50_000,"same root feeds two independent opposite ports after conserved split");
            h.assertTrue(source.energy().stored()==900_000,"one paid root batch, no duplicate fee");
            host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),2,false);fixture(h,recipe(2,false,1),()->{next(h,host);h.assertTrue(host.batch()==null&&host.outputs().count(0)==3,"balanced same-source split powers one capped-speed batch");});
            source.setEnabled(false);h.assertTrue(host.currentPower()==0,"root stop revokes both branch ports immediately");
        }finally{source.setEnabled(false);nodes.forEach(m->m.setEnabled(false));host.setEnabled(false);}h.succeed();
    }
    @GameTest(template="laser_empty") public static void newParticleFuelsKeepExactPaidWindowsAndPauseWhenFull(GameTestHelper h){
        for(int tier=1;tier<=3;tier++){
            var item=BuiltInRegistries.ITEM.get(ModContent.id("resonance_crystal_t"+tier));var fuel=ParticleFuelData.match(new ItemStack(item)).orElseThrow();
            h.assertTrue(fuel.inputEnergyPerBatch()==new long[]{250_000_000_000_000L,500_000_000_000_000L,1_000_000_000_000_000L}[tier-1]&&fuel.energyPerParticle()==new long[]{3_072_000_000_000L,4_096_000_000_000L,6_144_000_000_000L}[tier-1],"new throughput and per-particle production");
            var clock=new dev.overloadsim.core.ParticleClock();long particles=0,energy=0;int paid=0;
            for(int tick=0;tick<100;tick++){var full=clock.state();var paused=clock.advance(fuel.fuel(),true,10000,0);h.assertTrue(clock.state().equals(full)&&paused.producedFe()==0,"full output cannot consume paid window");var result=clock.advance(fuel.fuel(),true,10000,Long.MAX_VALUE);particles+=result.particlesUsed();energy+=result.producedFe();if(result.consumedItem())paid++;}
            h.assertTrue(paid==1&&clock.state().fuelRemaining()==0&&energy==particles*fuel.energyPerParticle()&&particles==100*fuel.inputEnergyPerBatch()/dev.overloadsim.core.ParticleClock.PROCESSING_UNIT,"exact 100 effective ticks paid by one item");
        }h.succeed();
    }
    @GameTest(template="laser_empty") public static void fluidOnlyRecipeAllowsUnrelatedInputItems(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.DIAMOND),7,false);host.manualFluidHandler(false).fill(new FluidStack(Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE);
        var recipe=new ResonanceRecipe(List.of(),List.of(new ItemStack(Items.GOLD_INGOT)),new FluidStack(Fluids.WATER,1000),FluidStack.EMPTY,List.of(1),100,1,5,8,0);
        fixture(h,recipe,()->{light(h,host,100,100,0,0,0,0);next(h,host);h.assertTrue(host.outputs().count(0)==1&&host.inputs().count(0)==7&&host.fluidInput().isEmpty(),"fluid-only recipe consumes its fluid, preserves unrelated items");});host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void realParticleConversionDebitsNewFuelsOncePerWindow(GameTestHelper h){
        var receiver=LaserMachineGameTests.build(h,h.absolutePos(new BlockPos(10,2,10)),LaserKind.RECEIVER,Direction.NORTH);receiver.checkStructure();
        for(int tier=1;tier<=3;tier++){
            var item=BuiltInRegistries.ITEM.get(ModContent.id("resonance_crystal_t"+tier));var data=receiver.saveMachine(h.getLevel().registryAccess());data.putInt("FuelRemaining",0);data.putInt("ParticleRemaining",0);data.putLong("FuelProcessingCredit",0);receiver.loadMachine(data,h.getLevel().registryAccess());receiver.checkStructure();
            receiver.fuelInput().setStackInSlot(0,new ItemStack(item,2));receiver.particles().load(20000);receiver.energy().load(0);
            for(int tick=0;tick<100;tick++)ParticleConversion.tick(receiver);
            var rule=ParticleFuelData.match(new ItemStack(item)).orElseThrow();long used=100*rule.inputEnergyPerBatch()/dev.overloadsim.core.ParticleClock.PROCESSING_UNIT;
            h.assertTrue(receiver.fuelInput().getStackInSlot(0).getCount()==1&&receiver.fuelRemaining()==0&&receiver.particles().stored()==20000-used&&receiver.energy().stored()==used*rule.energyPerParticle(),"real receiver accounts exact new crystal throughput");
            receiver.energy().load(receiver.energy().capacity());ParticleConversion.tick(receiver);h.assertTrue(receiver.fuelRemaining()==0&&receiver.fuelInput().getStackInSlot(0).getCount()==1,"full receiver does not buy another paid window");
        }receiver.particles().load(0);receiver.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void recipePriorityThenIdentifierChoosesOnlyOneBatch(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),6,false);
        fixture(h,recipe(1,false,1),()->{
            var base=recipe(1,false,1);var a=new ResonanceRecipe(base.inputs(),List.of(new ItemStack(Items.DIAMOND)),FluidStack.EMPTY,FluidStack.EMPTY,List.of(1),100,1,5,8,20000);
            var manager=h.getLevel().getRecipeManager();var all=new ArrayList<RecipeHolder<?>>(manager.getRecipes());all.add(new RecipeHolder<>(ModContent.id("resonance_test/z"),a));all.add(new RecipeHolder<>(ModContent.id("resonance_test/a"),a));manager.replaceRecipes(all);
            light(h,host,100,100,0,0,0,0);next(h,host);h.assertTrue(host.lastRecipe().endsWith("/a")&&host.outputs().count(0)==1&&host.inputs().count(0)==4,"highest priority, ascending ID, one batch only");
        });host.setEnabled(false);h.succeed();
    }
    private static boolean rejected(GameTestHelper h,com.google.gson.JsonElement json){
        try{return ResonanceRecipe.CODEC.codec().parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,h.getLevel().registryAccess()),json).error().isPresent();}catch(IllegalArgumentException error){return true;}
    }
    @GameTest(template="empty") public static void recipeIntegerFieldsCannotTruncateFractionsOrOverflow(GameTestHelper h){
        var ops=net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,h.getLevel().registryAccess());
        var base=ResonanceRecipe.CODEC.codec().encodeStart(ops,recipe(10,false,1)).getOrThrow().getAsJsonObject();
        for(var field:List.of("duration_ticks","tolerance_percent","max_speed","priority")){
            var json=base.deepCopy();json.addProperty(field,1.5);h.assertTrue(rejected(h,json),"fractional integer field rejected: "+field);
            json=base.deepCopy();json.addProperty(field,4294967297L);h.assertTrue(rejected(h,json),"out-of-range integer field rejected: "+field);
        }
        var json=base.deepCopy();var ratios=new com.google.gson.JsonArray();ratios.add(1.5);json.add("axis_ratios",ratios);h.assertTrue(rejected(h,json),"fractional axis ratio rejected");h.succeed();
    }
    @GameTest(template="laser_empty") public static void cancellationClearsOldLightBeforeNextRun(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),4,false);
        try{fixture(h,recipe(10,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);host.cancelBatch();
            h.assertTrue(host.currentPower()==0,"cancel clears all six old light leases");host.setEnabled(true);next(h,host);
            h.assertTrue(host.batch()==null&&host.progress()==0&&host.inputs().count(0)==4,"run after cancel must wait for fresh light");
        });}finally{host.setEnabled(false);}h.succeed();
    }
    @GameTest(template="laser_empty") public static void damagedResultListNeverConsumesInputsWithoutProduct(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),4,false);
        try{fixture(h,recipe(2,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);var original=host.saveMachine(h.getLevel().registryAccess());
            for(boolean wrongType:new boolean[]{false,true}){
                var saved=original.copy();var batch=saved.getCompound("Batch");batch.remove("Results");if(wrongType)batch.putString("Results","damaged list");
                host.loadMachine(saved,h.getLevel().registryAccess());host.checkStructure();light(h,host,100,100,0,0,0,0);next(h,host);
                h.assertTrue(host.batch()!=null&&host.batch().unresolved()&&host.inputs().count(0)==4&&host.outputs().empty(),"missing or wrong-type product list is inert, never a free debit");
                var raw=host.saveMachine(h.getLevel().registryAccess()).getCompound("Batch");h.assertTrue(wrongType?raw.getString("Results").equals("damaged list"):!raw.contains("Results"),"raw damaged list survives save");host.cancelBatch();
            }
        });}finally{host.setEnabled(false);}h.succeed();
    }
    @GameTest(template="laser_empty") public static void malformedSnapshotParametersStayCancellableAndPreserved(GameTestHelper h){
        var host=build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),4,false);
        try{fixture(h,recipe(2,false,1),()->{
            light(h,host,100,100,0,0,0,0);next(h,host);var original=host.saveMachine(h.getLevel().registryAccess());
            for(String field:List.of("Debit","Duration","Ratios","Prototypes")){
                var saved=original.copy();var tag=saved.getCompound("Batch");
                if(field.equals("Debit"))tag.putIntArray(field,new int[]{2});else if(field.equals("Duration"))tag.putInt(field,0);else if(field.equals("Ratios"))tag.putIntArray(field,new int[]{0});else tag.putString(field,"bad prototypes");
                host.loadMachine(saved,h.getLevel().registryAccess());host.checkStructure();light(h,host,100,100,0,0,0,0);next(h,host);
                h.assertTrue(host.batch()!=null&&host.batch().unresolved()&&host.inputs().count(0)==4&&host.outputs().empty(),"malformed field never breaks loading or settles: "+field);
                h.assertTrue(host.saveMachine(h.getLevel().registryAccess()).getCompound("Batch").get(field).equals(tag.get(field)),"malformed parameter is preserved raw");host.cancelBatch();
            }
            h.assertTrue(host.inputs().extract(0,64,false).getCount()==4,"cancel damaged snapshot preserves all inventory");
        });}finally{host.setEnabled(false);}h.succeed();
    }
}
