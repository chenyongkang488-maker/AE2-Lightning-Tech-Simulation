package dev.overloadsim.gametest;

import dev.overloadsim.resonance.*;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("overload_sim")
@PrefixGameTestTemplate(false)
public final class ResonancePortGameTests {
    @GameTest(template="laser_empty") public static void visualShellMatchesServerAirAndPortAliases(GameTestHelper h){
        var air=net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        for(var block:java.util.List.of(net.minecraft.world.level.block.Blocks.AIR,net.minecraft.world.level.block.Blocks.CAVE_AIR,net.minecraft.world.level.block.Blocks.VOID_AIR,dev.overloadsim.laser.LaserContent.LIGHT.get()))
            h.assertTrue(ResonanceShellVisuals.matchesCell(air,block.defaultBlockState()),"visual shell must accept the same beam air as the server: "+block);
        h.assertTrue(!ResonanceShellVisuals.matchesCell(air,net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()),"water does not count as beam air");
        var port=ResonanceContent.PORT.get().defaultBlockState();
        h.assertTrue(!ResonanceShellVisuals.matchesCell(port,dev.overloadsim.laser.LaserContent.PORT.get().defaultBlockState()),"shared ports cannot hide behind the shell");
        h.assertTrue(!ResonanceShellVisuals.matchesCell(port,net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState()),"ordinary glass is not a port alias");h.succeed();
    }
    @GameTest(template="laser_empty") public static void newControllerRejectsEveryItemAndFluidInput(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);
        for(var side:Direction.values()){
            var items=host.automation(side);boolean rejected=true;
            for(int slot=0;slot<items.getSlots();slot++)rejected &= items.insertItem(slot,new ItemStack(Items.IRON_INGOT),false).getCount()==1;
            h.assertTrue(rejected,"controller must expose only product slots, never accept material on "+side);
            h.assertTrue(host.fluidAutomation(side).fill(new FluidStack(Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE)==0,"controller fluid handler cannot fill");
        }host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void newInventoryHasExactlySixAddressableInputs(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.EAST);
        for(int slot=0;slot<6;slot++)h.assertTrue(host.inputs().insert(slot,new ItemStack(Items.DIAMOND),1_000_001,false)==1_000_000,"each port retains million capacity");
        boolean rejected=false;try{host.inputs().insert(6,new ItemStack(Items.COAL),1,false);}catch(IllegalArgumentException expected){rejected=true;}
        h.assertTrue(rejected,"a seventh material input must not exist");host.setEnabled(false);h.succeed();
    }

    @GameTest(template="laser_empty") public static void sixRealPortCapabilitiesAreIndependentAndComponentSafe(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.WEST);
        for(int i=0;i<6;i++){
            var pos=host.port(host.portFace(i));
            var cap=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,pos,Direction.UP);
            h.assertTrue(cap!=null&&cap.getSlots()==1,"actual static port has one input capability");
            var named=new ItemStack(Items.DIAMOND,64);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("port"+i));
            h.assertTrue(cap.insertItem(0,named,true).isEmpty()&&host.inputs().count(i)==0,"simulation doesn't mutate");
            h.assertTrue(cap.insertItem(0,named,false).isEmpty()&&host.inputs().count(i)==64,"six different component prototypes map correctly");
            h.assertTrue(cap.extractItem(0,64,false).isEmpty(),"automation cannot extract material");
            h.assertTrue(cap.insertItem(0,new ItemStack(Items.DIAMOND),false).getCount()==1,"different component is not merged");
            var fluid=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,pos,Direction.DOWN);
            h.assertTrue(fluid!=null&&fluid.fill(new FluidStack(Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE)==1000,"each optical port fills shared tank");
            h.assertTrue(fluid.drain(1000,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"automation cannot steal input fluid");
        }h.assertTrue(host.fluidInput().getAmount()==6000,"six ports share one tank");host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void cachedPortAccessDiesAfterRemovalAndControllerReplacement(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);var pos=host.port(Direction.UP);
        var cap=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,pos,Direction.UP);
        var fluid=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
        h.assertTrue(cap!=null&&fluid!=null,"formed port exposes capabilities");
        h.getLevel().setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.assertTrue(cap.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1&&fluid.fill(new FluidStack(Fluids.WATER,1),IFluidHandler.FluidAction.EXECUTE)==0,"broken structure invalidates cached handles");
        h.getLevel().setBlockAndUpdate(pos,ResonanceContent.PORT.get().defaultBlockState());host.checkStructure();
        h.assertTrue(cap.insertItem(0,new ItemStack(Items.IRON_INGOT),false).isEmpty(),"same owner rebuild resumes access");
        var location=host.getBlockPos();var state=host.getBlockState();host.setRemoved();h.getLevel().removeBlockEntity(location);
        var replacement=new ResonanceChamberBlockEntity(location,state);h.getLevel().setBlockEntity(replacement);replacement.checkStructure();
        h.assertTrue(cap.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1&&replacement.inputs().empty(),"stale handle cannot enter new owner");replacement.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void localPortSlotsKeepTheirIdentityInFourFacings(GameTestHelper h){
        for(var face:Direction.Plane.HORIZONTAL){
            var host=ResonanceGameTests.build(h,face);var positions=new java.util.HashSet<net.minecraft.core.BlockPos>();
            for(int i=0;i<6;i++){
                var direction=host.portFace(i);h.assertTrue(host.portSlot(host.port(direction))==i&&positions.add(host.port(direction)),"local face is bijective");
                host.inputs().insert(i,new ItemStack(Items.IRON_INGOT),i+1,false);
            }
            h.assertTrue(host.portFace(2)==face&&host.portFace(3)==face.getOpposite(),"front/back follow controller facing");
            var saved=host.saveMachine(h.getLevel().registryAccess());host.loadMachine(saved,h.getLevel().registryAccess());host.checkStructure();
            for(int i=0;i<6;i++)h.assertTrue(host.inputs().count(i)==i+1,"local input positions persist");
            host.setEnabled(false);host.template().keySet().forEach(pos->h.getLevel().setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        }h.succeed();
    }
    @GameTest(template="laser_empty") public static void legacyNineSlotsStayWithdrawOnlyAndNeverPlanNewBatch(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);var old=new ResonanceBuffer();
        old.insert(0,new ItemStack(Items.IRON_INGOT),4,false);old.insert(6,new ItemStack(Items.COAL),300,false);old.insert(8,new ItemStack(Items.DIAMOND),1_000_000,false);
        var tag=host.saveMachine(h.getLevel().registryAccess());tag.remove("InputLayoutVersion");tag.put("Inputs",old.save(h.getLevel().registryAccess()));host.loadMachine(tag,h.getLevel().registryAccess());host.checkStructure();
        h.assertTrue(host.inputs().empty()&&host.legacyInputs().count(8)==1_000_000,"all nine old slots preserved separately");
        host.loadMachine(host.saveMachine(h.getLevel().registryAccess()),h.getLevel().registryAccess());host.checkStructure();
        h.assertTrue(host.legacyInputs().count(6)==300&&host.legacyInputs().extract(0,64,false).getCount()==4,"second save doesn't migrate twice, legacy items can leave");
        h.assertTrue(host.saveMachine(h.getLevel().registryAccess()).getInt("InputLayoutVersion")==2,"actual inventory version persists");host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void directUseAndSinglePortMenuCannotTouchOtherInputs(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);var player=player(h);var pos=host.port(Direction.UP);player.setPos(pos.getCenter());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND,23));click(h,player,pos);
        int slot=host.portSlot(pos);h.assertTrue(host.inputs().count(slot)==23&&player.getMainHandItem().isEmpty(),"held stack inserts into actual clicked port");
        click(h,player,pos);h.assertTrue(player.containerMenu instanceof ResonanceMenu,"empty hand opens real menu");var menu=(ResonanceMenu)player.containerMenu;
        h.assertTrue(menu.portSlot==slot,"menu anchored to single port");
        menu.setCarried(new ItemStack(Items.IRON_INGOT,7));menu.receiveClientAction("resonanceItem",Integer.toString(((slot+1)%6)*3));
        h.assertTrue(host.inputs().count((slot+1)%6)==0,"other port cannot be modified through menu");
        menu.setCarried(ItemStack.EMPTY);menu.quickMoveStack(player,slot);h.assertTrue(host.inputs().count(slot)==0,"shift takes selected port into ordinary inventory");
        player.containerMenu=player.inventoryMenu;player.setPos(host.getBlockPos().getCenter());ResonanceMenuAccess.open(host,host.getBlockPos(),player);
        var control=(ResonanceMenu)player.containerMenu;player.getInventory().setItem(9,new ItemStack(Items.COAL,12));
        for(int index=ResonanceMenu.DISPLAYS;index<control.slots.size();index++)control.quickMoveStack(player,index);
        h.assertTrue(host.inputs().empty(),"controller shift-click cannot enter any raw slot");player.discard();host.setEnabled(false);h.succeed();
    }

    @GameTest(template="laser_empty") public static void oldPinnedNineSlotBatchCommitsOnlyOldGoodsThenUsesPorts(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.SOUTH);var old=new ResonanceBuffer();old.insert(8,new ItemStack(Items.IRON_INGOT),4,false);
        var recipe=ResonanceGameTests.recipe(4,false,1);var batch=ResonanceBatch.plan(dev.overloadsim.ModContent.id("legacy/resonance"),recipe,old,host.outputs(),FluidStack.EMPTY,FluidStack.EMPTY);batch.work=1500;
        var tag=host.saveMachine(h.getLevel().registryAccess());tag.remove("InputLayoutVersion");tag.put("Inputs",old.save(h.getLevel().registryAccess()));tag.put("Batch",batch.save(h.getLevel().registryAccess()));host.loadMachine(tag,h.getLevel().registryAccess());host.checkStructure();
        host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),10,false);
        h.assertTrue(host.legacyInputs().extract(8,64,false).getCount()==2&&host.legacyInputs().count(8)==2,"old batch reserves only old two");
        ResonanceGameTests.fixture(h,recipe,()->{
            ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);
            h.assertTrue(host.batch().work==2500,"old fractional progress continues");
            var saved=host.saveMachine(h.getLevel().registryAccess());host.loadMachine(saved,h.getLevel().registryAccess());host.checkStructure();
            ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);ResonanceGameTests.next(h,host);
            h.assertTrue(host.batch()==null&&host.legacyInputs().empty()&&host.inputs().count(0)==10&&host.outputs().count(0)==3,"old batch completes once without touching new port goods");
            ResonanceGameTests.next(h,host);h.assertTrue(host.batch()!=null&&host.batch().debit.length==6&&host.inputs().extract(0,64,true).getCount()==8,"next batch locks only six-port goods");
        });host.cancelBatch();h.succeed();
    }
    @GameTest(template="laser_empty") public static void legacyMaterialsAreNeverUsedForNewRecipesAndCancelUnlocksThem(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);var old=new ResonanceBuffer();old.insert(8,new ItemStack(Items.IRON_INGOT),12,false);
        var tag=host.saveMachine(h.getLevel().registryAccess());tag.remove("InputLayoutVersion");tag.put("Inputs",old.save(h.getLevel().registryAccess()));host.loadMachine(tag,h.getLevel().registryAccess());host.checkStructure();
        ResonanceGameTests.fixture(h,ResonanceGameTests.recipe(2,false,1),()->{ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);h.assertTrue(host.batch()==null&&host.outputs().empty()&&host.legacyInputs().count(8)==12,"legacy goods don't start new production");});host.cancelBatch();h.succeed();
    }
    @GameTest(template="laser_empty") public static void oldPartsRejectAndPausePinnedCrystalUntilManualReplacement(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.EAST);
        var r=ResonanceGameTests.recipe(2,false,1);
        var recipe=new ResonanceRecipe(r.inputs(),java.util.List.of(new ItemStack(ResonanceContent.T2.get())),FluidStack.EMPTY,FluidStack.EMPTY,r.axisRatios(),100,2,5,8,10000);
        host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),2,false);
        ResonanceGameTests.fixture(h,recipe,()->{
            ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);
            h.assertTrue(host.targetTier()==2&&host.progress()==1,"tier from actual output");
            var pairs=java.util.Map.of(ResonanceContent.FRAME.get(),dev.overloadsim.laser.LaserContent.FRAME.get(),
                    ResonanceContent.GLASS.get(),dev.overloadsim.laser.LaserContent.GLASS.get(),
                    ResonanceContent.PORT.get(),dev.overloadsim.laser.LaserContent.PORT.get());
            pairs.forEach((required,old)->{
                var pos=host.template().entrySet().stream().filter(e->e.getValue().is(required)).findFirst().orElseThrow().getKey();
                h.getLevel().setBlockAndUpdate(pos,old.defaultBlockState());host.checkStructure();ResonanceGameTests.next(h,host);
                h.assertTrue(!host.formed()&&host.status().equals("replace_parts")&&host.targetTier()==2&&host.progress()==1&&host.inputs().count(0)==2,"legacy part must pause without loss");
                h.assertTrue(h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,pos,Direction.UP)==null,"no legacy input");
                h.getLevel().setBlockAndUpdate(pos,required.defaultBlockState());host.checkStructure();
                h.assertTrue(host.formed()&&host.currentPower()==0,"replacement requires fresh light");
            });
            ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);
            h.assertTrue(host.targetTier()==0&&host.inputs().empty()&&host.outputs().count(0)==1&&host.outputs().prototype(0).is(ResonanceContent.T2.get()),"resume exactly once and return to idle");
        });
        var external=host.center().offset(12,0,0);h.getLevel().setBlockAndUpdate(external,ResonanceContent.PORT.get().defaultBlockState());
        h.assertTrue(h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,external,Direction.UP)==null,"standalone port is not another inventory");host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void fluidBucketUsesSharedTankBeforeItemSlotAndReturnsContainer(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);var player=player(h);var pos=host.port(Direction.NORTH);player.setPos(pos.getCenter());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));click(h,player,pos);
        h.assertTrue(host.fluidInput().getAmount()==1000&&host.inputs().empty()&&player.getMainHandItem().is(Items.BUCKET),"filled bucket empties without occupying raw item slot");
        click(h,player,pos);h.assertTrue(host.fluidInput().isEmpty()&&player.getMainHandItem().is(Items.WATER_BUCKET),"empty bucket manually recovers unreserved input");
        player.discard();host.setEnabled(false);h.succeed();
    }
    @GameTest(template="empty") public static void dedicatedPortHasNonCircularCraftingRecipe(GameTestHelper h){
        for(boolean glass:new boolean[]{false,true}){
            var part=glass?ResonanceContent.GLASS.get():ResonanceContent.FRAME.get();
            var original=glass?dev.overloadsim.laser.LaserContent.GLASS.get():dev.overloadsim.laser.LaserContent.FRAME.get();
            var id=dev.overloadsim.ModContent.id(glass?"laser_resonance_glass":"laser_resonance_frame");
            var conversion=h.getLevel().getRecipeManager().byKey(id).orElseThrow().value();
            var result=conversion.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(result.is(part.asItem())&&result.getCount()==8&&conversion.getIngredients().size()==9,"eight dedicated parts per craft");
            for(int i=0;i<9;i++){
                var slot=conversion.getIngredients().get(i);
                h.assertTrue(slot.test(new ItemStack(i==4?Items.AMETHYST_SHARD:original.asItem()))&&!slot.test(new ItemStack(part)),"one shard surrounded by eight matching originals");
            }
        }
        var value=h.getLevel().getRecipeManager().byKey(dev.overloadsim.ModContent.id("laser_resonance_port")).orElseThrow().value();
        h.assertTrue(value.getResultItem(h.getLevel().registryAccess()).is(ResonanceContent.PORT_ITEM.get()),"dedicated optical input port is craftable");
        h.assertTrue(value.getIngredients().size()==2&&value.getIngredients().stream().anyMatch(x->x.test(new ItemStack(Items.HOPPER)))&&value.getIngredients().stream().anyMatch(x->x.test(new ItemStack(dev.overloadsim.laser.LaserContent.PORT.get()))),"old port + hopper without controller dependency");h.succeed();
    }

    @GameTest(template="laser_empty") public static void sevenDistinctIngredientsShowCapacityReasonInsteadOfIdle(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);
        var kinds=java.util.List.of(Items.IRON_INGOT,Items.GOLD_INGOT,Items.COAL,Items.DIAMOND,Items.EMERALD,Items.REDSTONE,Items.LAPIS_LAZULI);
        var ingredients=kinds.stream().map(item->new com.moakiee.ae2lt.machine.overloadfactory.recipe.OverloadProcessingIngredient(net.minecraft.world.item.crafting.Ingredient.of(item),1)).toList();
        var base=ResonanceGameTests.recipe(2,false,1);var recipe=new ResonanceRecipe(ingredients,base.results(),FluidStack.EMPTY,FluidStack.EMPTY,base.axisRatios(),100,2,5,8,10000);
        for(int i=0;i<6;i++)host.inputs().insert(i,new ItemStack(kinds.get(i)),1,false);
        ResonanceGameTests.fixture(h,recipe,()->{ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);h.assertTrue(host.batch()==null&&host.status().equals("input_capacity"),"six slots must explain seven-kind recipe incompatibility");});host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void controllerRejectsForgedInputPacketsAndLegacyViewOnlyWithdraws(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);var player=player(h);player.setPos(host.getBlockPos().getCenter());ResonanceMenuAccess.open(host,host.getBlockPos(),player);var menu=(ResonanceMenu)player.containerMenu;
        menu.setCarried(new ItemStack(Items.DIAMOND,8));menu.receiveClientAction("resonanceItem","0");h.assertTrue(host.inputs().empty()&&menu.getCarried().getCount()==8,"forged raw input packet denied at controller");
        menu.setCarried(new ItemStack(Items.WATER_BUCKET));menu.receiveClientAction("resonanceFluid","0");h.assertTrue(host.fluidInput().isEmpty()&&menu.getCarried().is(Items.WATER_BUCKET),"forged controller input-fluid packet denied");
        host.legacyInputs().insert(0,new ItemStack(Items.DIAMOND),4,false);menu.receiveClientAction("resonanceLegacy","");
        menu.setCarried(new ItemStack(Items.IRON_INGOT));menu.receiveClientAction("resonanceItem","0");h.assertTrue(host.legacyInputs().count(0)==4&&menu.getCarried().is(Items.IRON_INGOT),"compatibility view refuses inserts");
        menu.setCarried(ItemStack.EMPTY);menu.receiveClientAction("resonanceItem","0");h.assertTrue(menu.getCarried().getCount()==4&&host.legacyInputs().empty(),"legacy contents can be recovered through controller");player.discard();host.setEnabled(false);h.succeed();
    }

    @GameTest(template="laser_empty") public static void repeatedIngredientEntriesCanShareOnePort(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),14,false);
        var ingredient=new com.moakiee.ae2lt.machine.overloadfactory.recipe.OverloadProcessingIngredient(net.minecraft.world.item.crafting.Ingredient.of(Items.IRON_INGOT),2);
        var base=ResonanceGameTests.recipe(2,false,1);var recipe=new ResonanceRecipe(java.util.Collections.nCopies(7,ingredient),base.results(),FluidStack.EMPTY,FluidStack.EMPTY,base.axisRatios(),100,2,5,8,10000);
        h.assertTrue(recipe.minimumMaterialSlots()==1,"seven repeated predicates need only one stack type");
        ResonanceGameTests.fixture(h,recipe,()->{ResonanceGameTests.light(h,host,100,100,0,0,0,0);ResonanceGameTests.next(h,host);ResonanceGameTests.next(h,host);h.assertTrue(host.outputs().count(0)==3&&host.inputs().empty(),"entry count is not a six-kind limit");});host.setEnabled(false);h.succeed();
    }
    @GameTest(template="laser_empty") public static void portCapabilityNeverReturnsIllegalUnstackableDisplayStack(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_SWORD),100,false);
        var cap=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,host.port(Direction.DOWN),Direction.UP);
        h.assertTrue(cap.getStackInSlot(0).getCount()==1&&host.inputs().count(0)==100,"capability inspection returns a legal sword stack without changing bulk count");host.setEnabled(false);h.succeed();
    }

    @GameTest(template="laser_empty") public static void impossibleOtherRecipeNeverMasksPreparedRecipeOpticalPause(GameTestHelper h){
        var host=ResonanceGameTests.build(h,Direction.NORTH);host.inputs().insert(0,new ItemStack(Items.IRON_INGOT),2,false);
        var high=ResonanceGameTests.recipe(2,false,1);
        var kinds=java.util.List.of(Items.IRON_INGOT,Items.GOLD_INGOT,Items.COAL,Items.DIAMOND,Items.EMERALD,Items.REDSTONE,Items.LAPIS_LAZULI);
        var ingredients=kinds.stream().map(item->new com.moakiee.ae2lt.machine.overloadfactory.recipe.OverloadProcessingIngredient(net.minecraft.world.item.crafting.Ingredient.of(item),1)).toList();
        var low=new ResonanceRecipe(ingredients,high.results(),FluidStack.EMPTY,FluidStack.EMPTY,high.axisRatios(),100,2,5,8,-10000);
        var manager=h.getLevel().getRecipeManager();var original=java.util.List.copyOf(manager.getRecipes());var entries=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(original);entries.add(new net.minecraft.world.item.crafting.RecipeHolder<>(dev.overloadsim.ModContent.id("test/other_impossible"),low));manager.replaceRecipes(entries);
        try{ResonanceGameTests.fixture(h,high,()->{ResonanceGameTests.next(h,host);h.assertTrue(host.batch()==null&&host.status().equals(high.match(new long[6]).reason()),"missing opposing light reason must survive unrelated capacity diagnostic");});}finally{manager.replaceRecipes(original);host.setEnabled(false);}h.succeed();
    }
    private static void click(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,net.minecraft.core.BlockPos pos){
        player.gameMode.useItemOn(player,h.getLevel(),player.getMainHandItem(),net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
    }
    private static net.minecraft.server.level.ServerPlayer player(GameTestHelper h){
        var p=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"port-input")){
            @Override public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider provider,java.util.function.Consumer<net.minecraft.network.RegistryFriendlyByteBuf> writer){containerMenu=provider.createMenu(1,getInventory(),this);return java.util.OptionalInt.of(1);}
        };p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getInventory().clearContent();return p;
    }
}
