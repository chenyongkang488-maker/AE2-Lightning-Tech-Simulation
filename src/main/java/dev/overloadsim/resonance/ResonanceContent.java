package dev.overloadsim.resonance;

import appeng.blockentity.AEBaseBlockEntity;
import dev.overloadsim.*;
import dev.overloadsim.laser.LaserPartBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.registries.*;

public final class ResonanceContent {
    public static final DeferredBlock<LaserPartBlock> FRAME=ModContent.BLOCKS.register("laser_resonance_frame",()->new LaserPartBlock(false));
    public static final DeferredBlock<LaserPartBlock> GLASS=ModContent.BLOCKS.register("laser_resonance_glass",()->new LaserPartBlock(true));
    public static final DeferredItem<BlockItem> FRAME_ITEM=ModContent.ITEMS.registerSimpleBlockItem(FRAME);
    public static final DeferredItem<BlockItem> GLASS_ITEM=ModContent.ITEMS.registerSimpleBlockItem(GLASS);
    public static final DeferredBlock<ResonancePortBlock> PORT=ModContent.BLOCKS.register("laser_resonance_port",ResonancePortBlock::new);
    public static final DeferredItem<BlockItem> PORT_ITEM=ModContent.ITEMS.registerSimpleBlockItem(PORT);
    public static final DeferredBlock<ResonanceChamberBlock> CONTROLLER=ModContent.BLOCKS.register("laser_resonance_chamber",ResonanceChamberBlock::new);
    public static final DeferredItem<BlockItem> CONTROLLER_ITEM=ModContent.ITEMS.registerSimpleBlockItem(CONTROLLER);
    public static final DeferredItem<Item> T1=ModContent.ITEMS.registerSimpleItem("resonance_crystal_t1");
    public static final DeferredItem<Item> T2=ModContent.ITEMS.registerSimpleItem("resonance_crystal_t2");
    public static final DeferredItem<Item> T3=ModContent.ITEMS.registerSimpleItem("resonance_crystal_t3");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,OverloadSimulation.ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,OverloadSimulation.ID);
    private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,OverloadSimulation.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,OverloadSimulation.ID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<ResonanceChamberBlockEntity>> CONTROLLER_ENTITY=ENTITIES.register("laser_resonance_chamber",()->BlockEntityType.Builder.of(ResonanceChamberBlockEntity::new,CONTROLLER.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<ResonanceMenu>> MENU=MENUS.register("laser_resonance_chamber",ResonanceMenu::createType);
    public static final DeferredHolder<RecipeType<?>,RecipeType<ResonanceRecipe>> RECIPE_TYPE=TYPES.register("laser_resonance",()->new RecipeType<>(){});
    public static final DeferredHolder<RecipeSerializer<?>,RecipeSerializer<ResonanceRecipe>> SERIALIZER=SERIALIZERS.register("laser_resonance",ResonanceRecipe.Serializer::new);
    private ResonanceContent(){}
    public static void register(IEventBus bus){ENTITIES.register(bus);MENUS.register(bus);TYPES.register(bus);SERIALIZERS.register(bus);}
    public static void setup(){
        CONTROLLER.get().setBlockEntity(ResonanceChamberBlockEntity.class,CONTROLLER_ENTITY.get(),null,(l,p,s,h)->h.tick());
        AEBaseBlockEntity.registerBlockEntityItem(CONTROLLER_ENTITY.get(),CONTROLLER_ITEM.get());ResonanceStructureIndex.register();
    }
    public static void capabilities(RegisterCapabilitiesEvent e){
        e.registerBlock(Capabilities.ItemHandler.BLOCK,(level,pos,state,be,side)->ResonancePortAccess.items(level,pos),PORT.get());
        e.registerBlock(Capabilities.FluidHandler.BLOCK,(level,pos,state,be,side)->ResonancePortAccess.fluids(level,pos),PORT.get());
        e.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,CONTROLLER_ENTITY.get(),(h,c)->h);
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK,CONTROLLER_ENTITY.get(),(h,s)->h.automation(s));
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK,CONTROLLER_ENTITY.get(),(h,s)->h.fluidAutomation(s));
    }
}
