package dev.overloadsim.client;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.SlotSemantics;
import com.moakiee.ae2lt.api.frequency.FrequencyApi;
import dev.overloadsim.resonance.ResonanceMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

/** Two compact bulk grids retain the familiar AE toolbar and ordinary player inventory. */
public final class ResonanceScreen extends AEBaseScreen<ResonanceMenu> {
    private static final int TEXT = 0x413F54;
    private boolean optics;
    private final java.util.List<Button> ports=new ArrayList<>();
    private Button run,processTab,opticsTab,cancel,legacy;
    private final Button build;
    private final Button projection;
    private final TextureToggleButton eject;
    private final TextureToggleButton network;

    public ResonanceScreen(ResonanceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, StyleManager.loadStyleDoc("/screens/overload_sim/resonance.json"));
        var frequency = new TextureToggleButton(TextureToggleButton.ButtonType.FREQUENCY_BIND,
                b -> FrequencyApi.openBindingScreen(menu));
        frequency.setTooltipAt(0, List.of(Component.translatable("gui.overload_sim.frequency")));
        addToLeftToolbar(frequency);
        build = addToLeftToolbar(new IconButton(b -> menu.autoBuild()) {
            @Override protected Icon getIcon() { return Icon.PLACEMENT_BLOCK; }
            @Override public List<Component> getTooltipMessage() {
                var lines = new ArrayList<Component>();
                lines.add(Component.translatable("gui.overload_sim.construction.auto_build"));
                lines.add(Component.translatable("gui.overload_sim.construction.auto_build_hint"));
                if (!menu.buildFeedback.isEmpty() && minecraft.level != null) {
                    var feedback = Component.Serializer.fromJson(menu.buildFeedback, minecraft.level.registryAccess());
                    if (feedback != null) lines.add(feedback);
                }
                return lines;
            }
        });
        build.setMessage(Component.translatable("gui.overload_sim.construction.auto_build"));
        projection = addToLeftToolbar(new IconButton(b -> {
            ConstructionProjection.toggleResonance(menu.host());
            if (minecraft.player != null) minecraft.player.closeContainer();
        }) {
            @Override protected Icon getIcon() { return Icon.PATTERN_ACCESS_SHOW; }
            @Override public List<Component> getTooltipMessage() {
                return List.of(Component.translatable("gui.overload_sim.construction.projection"),
                        Component.translatable("gui.overload_sim.construction.projection_hint"));
            }
        });
        projection.setMessage(Component.translatable("gui.overload_sim.construction.projection"));
        eject = outputToggle(menu, false);
        network = outputToggle(menu, true);
        addToLeftToolbar(eject);
        addToLeftToolbar(network);
    }

    private static TextureToggleButton outputToggle(ResonanceMenu menu, boolean network) {
        var button = new TextureToggleButton(TextureToggleButton.ButtonType.AUTO_EXPORT,
                b -> { if (network) menu.toggleNetworkExport(); else menu.toggleEject(); });
        String label = "gui.overload_sim.resonance." + (network ? "network_export" : "eject");
        var hint = Component.translatable("gui.overload_sim.resonance." + (network ? "network_hint" : "eject_hint"));
        button.setTooltipOn(List.of(Component.translatable(label, Component.translatable("gui.overload_sim.enabled")), hint));
        button.setTooltipOff(List.of(Component.translatable(label, Component.translatable("gui.overload_sim.disabled")), hint));
        return button;
    }

    @Override protected void init() {
        super.init();
        ports.clear();
        processTab=addRenderableWidget(Button.builder(Component.translatable("gui.overload_sim.resonance.processing"),b->{optics=false;}).bounds(leftPos+8,topPos+22,50,18).build());
        opticsTab=addRenderableWidget(Button.builder(Component.translatable("gui.overload_sim.resonance.optics"),b->{optics=true;}).bounds(leftPos+60,topPos+22,45,18).build());
        run=addRenderableWidget(Button.builder(Component.literal(""),b->menu.toggleRunning()).bounds(leftPos+109,topPos+22,37,18).build());
        cancel=addRenderableWidget(Button.builder(Component.translatable("gui.overload_sim.resonance.cancel"),b->menu.cancelBatch()).bounds(leftPos+148,topPos+22,44,18).build());
        legacy=addRenderableWidget(Button.builder(Component.translatable("gui.overload_sim.resonance.legacy"),b->menu.toggleLegacy()).bounds(leftPos+27,topPos+60,62,12).build());
        for(int side=0;side<6;side++){final int face=side;ports.add(addRenderableWidget(Button.builder(Component.empty(),b->menu.toggleInput(face)).bounds(leftPos+9+(side%2)*94,topPos+74+(side/2)*23,88,18).build()));}
        setTextHidden(TEXT_ID_DIALOG_TITLE, true);
        setSlotsHidden(SlotSemantics.MACHINE_INPUT, false);
        setSlotsHidden(SlotSemantics.MACHINE_OUTPUT, false);
        setSlotsHidden(SlotSemantics.PLAYER_INVENTORY, false);
        setSlotsHidden(SlotSemantics.PLAYER_HOTBAR, false);
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        boolean port=menu.portSlot>=0;
        if(port)optics=false;
        processTab.visible=opticsTab.visible=run.visible=cancel.visible=!port;
        legacy.visible=!port&&!optics&&(menu.hasLegacy||menu.legacyView);legacy.setMessage(Component.translatable("gui.overload_sim.resonance."+(menu.legacyView?"ports_view":"legacy")));
        setSlotsHidden(SlotSemantics.MACHINE_INPUT,optics);setSlotsHidden(SlotSemantics.MACHINE_OUTPUT,optics||port);
        for(int i=0;i<ResonanceMenu.INPUTS;i++){
            var slot=(appeng.menu.slot.AppEngSlot)menu.slots.get(i);
            slot.setActive(!optics&&(port?i==menu.portSlot:menu.legacyView||i<6));
            slot.x=port?79:33+(i%3)*18;slot.y=port?92:75+(i/3)*18;
        }
        run.setMessage(Component.translatable("gui.overload_sim.resonance."+(menu.enabled?"stop":"run")));
        for(int side=0;side<6;side++){var button=ports.get(side);button.visible=optics;boolean open=(menu.inputMask&(1<<side))!=0;button.setMessage(Component.translatable("gui.overload_sim.resonance.face."+side).append(" "+LaserScreen.compact(menu.portPower(side))+(open?"":" X")));button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.overload_sim.resonance."+(open?"receive":"closed")).append("\n"+LaserScreen.compact(menu.portPower(side))+" FE/20t ("+menu.portPower(side)+")\n").append(Component.translatable("gui.overload_sim.resonance.upstream_cost"))));}
        build.active = !menu.formed&&!port;
        projection.active = !menu.formed&&!port;
        eject.active=network.active=!port;
        eject.setState(menu.eject);
        network.setState(menu.networkExport);
    }

    @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float partial) {
        panel(g, x, y, imageWidth, imageHeight);
        g.fill(x + 5, y + 5, x + imageWidth - 5, y + 19, 0xFFF4D4E8);
        if(!optics){panel(g, x + 7, y + 69,menu.portSlot>=0?187:82, 65);if(menu.portSlot<0)panel(g, x + 112, y + 69, 82, 65);}
        panel(g, x + 16, y + 156, 168, 58);
        panel(g, x + 16, y + 214, 168, 22);
        for (var slot : menu.slots) if (slot.isActive())
            SimulationScreen.icon(g, Icon.SLOT_BACKGROUND, x + slot.x - 1, y + slot.y - 1);
        if(!optics){
            if(menu.portSlot<0)SimulationScreen.icon(g, Icon.ARROW_RIGHT, x + 91, y + 92);
            bar(g,x+91,y+114,18,menu.progress,menu.cycleTicks,0xFFED99C5);
            fluidTank(g,x+10,y+71,menu.inputFluidDisplay,menu.tankCapacity);
            if(menu.portSlot<0)fluidTank(g,x+180,y+71,menu.outputFluidDisplay,menu.tankCapacity);
        }
        g.fill(x+12,y+148,x+188,y+149,0xFFB5A9BC);
    }

    public boolean showsProcessingRecipes(){return menu.portSlot<0&&!optics&&!menu.legacyView;}
    private static void fluidTank(GuiGraphics g,int x,int y,GenericStack display,int capacity){
        g.fill(x,y,x+14,y+60,0xFF77768C);
        g.fill(x+1,y+1,x+13,y+59,0xFFFDF8FC);
        g.fill(x+2,y+2,x+12,y+58,0xFFAAACC1);
        if(display!=null&&display.what() instanceof AEFluidKey key&&display.amount()>0){
            var fluid=key.toStack(1);var properties=IClientFluidTypeExtensions.of(fluid.getFluid());
            var texture=properties.getStillTexture(fluid);
            if(texture!=null){
                var sprite=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
                int color=properties.getTintColor(fluid);
                int fill=Math.clamp((int)Math.ceil(display.amount()*56.0/Math.max(1,capacity)),1,56);
                g.enableScissor(x+2,y+58-fill,x+12,y+58);
                for(int bottom=y+58;bottom>y+58-fill;bottom-=16)
                    g.blit(x+2,bottom-16,0,10,16,sprite,(color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,(color>>>24)/255f);
                g.disableScissor();
            }
        }
        for(int tick=0;tick<6;tick++)g.fill(x+8,y+5+tick*10,x+13,y+6+tick*10,0xFFFDF8FC);
    }

    static void panel(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, 0xFF77768C);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFFDF8FC);
        g.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xFFD8D7E1);
    }

    private static void bar(GuiGraphics g, int x, int y, int width, long amount, long capacity, int color) {
        g.fill(x, y, x + width, y + 5, 0xFF9391A8);
        int fill = capacity <= 0 ? 0 : (int) (width * Math.clamp(amount, 0, capacity) / capacity);
        g.fill(x, y, x + fill, y + 5, color);
    }

    @Override public void drawFG(GuiGraphics g, int x, int y, int mx, int my) {
        text(g,menu.portSlot>=0?Component.translatable("gui.overload_sim.resonance.port_title",Component.translatable("gui.overload_sim.resonance.local_face."+menu.portSlot)):title,8,7,184);
        text(g,Component.translatable("gui.overload_sim.resonance.status."+menu.status),10,43,180);
        if(optics){
            text(g,Component.literal(menu.spec.isEmpty()?"-":menu.spec),10,55,180);
            text(g,Component.translatable("gui.overload_sim.resonance.port_hint"),10,65,180);
            text(g,Component.translatable("gui.overload_sim.resonance.upstream_cost"),10,140,180);
        }else{
            text(g,Component.translatable("gui.overload_sim.resonance.speed",String.format(java.util.Locale.ROOT,"%.3f",menu.speedMilli/1000.0)),10,54,125);
            long percent=Math.clamp(menu.progress*1000L/Math.max(1,menu.cycleTicks),0,1000);
            text(g,Component.literal((percent/10)+"."+(percent%10)+"%"),145,54,45);
            if(!legacy.visible)text(g,Component.translatable("gui.overload_sim.resonance."+(menu.portSlot>=0?"port_inputs":"ports_view")),33,64,menu.portSlot>=0?150:60);
            if(menu.portSlot>=0){text(g,Component.translatable("gui.overload_sim.resonance.port_put"),108,84,79);text(g,Component.translatable("gui.overload_sim.resonance.port_take"),108,99,79);}
            if(menu.portSlot<0)text(g,Component.translatable("gui.overload_sim.resonance.outputs"),115,64,55);
            text(g,Component.translatable("gui.overload_sim.resonance.fluid_input_compact",LaserScreen.compact(menu.inputFluidAmount)),10,137,79);
            if(menu.portSlot<0)text(g,Component.translatable("gui.overload_sim.resonance.fluid_output_compact",LaserScreen.compact(menu.outputFluidAmount)),112,137,82);
        }
        text(g, Component.translatable("container.inventory"), 20, 150, 162);
    }

    private void text(GuiGraphics g, Component component, int x, int y, int width) {
        g.drawString(font, font.plainSubstrByWidth(component.getString(), width), x, y, TEXT, false);
    }

    @Override public void renderSlot(GuiGraphics g, Slot slot) {
        if (slot.index < 0 || slot.index >= ResonanceMenu.DISPLAYS) { super.renderSlot(g, slot); return; }
        var item = slot.getItem();
        if (item.isEmpty()) return;
        g.renderItem(item.copyWithCount(1), slot.x, slot.y);
        long amount = menu.quantity(slot.index);
        if (amount <= 0) return;
        String count = amount >= 1_000_000 ? amount / 1_000_000 + "M" : amount >= 1_000 ? amount / 1_000 + "k" : Long.toString(amount);
        float scale = 0.65f;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, count, (int) ((slot.x + 17 - font.width(count) * scale) / scale),
                (int) ((slot.y + 11) / scale), 0xFFFFFF, true);
        g.pose().popPose();
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        int fluid=fluidUnderMouse(x,y);
        if(fluid>=0){if((menu.portSlot>=0?fluid==0:fluid==1)&&(button==0||button==1))menu.requestFluid(fluid);return true;}
        var slot = getSlotUnderMouse();
        if (slot != null && slot.index >= 0 && slot.index < ResonanceMenu.DISPLAYS) {
            if ((menu.portSlot>=0?slot.index==menu.portSlot:slot.index>=9||menu.legacyView)&&(button==0||button==1)) menu.requestItem(slot.index, hasShiftDown() ? 2 : button);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
    private int fluidUnderMouse(double x,double y){
        if(optics||y<topPos+71||y>=topPos+131)return -1;
        return x>=leftPos+10&&x<leftPos+24?0:menu.portSlot<0&&x>=leftPos+180&&x<leftPos+194?1:-1;
    }

    @Override protected void slotClicked(Slot slot, int index, int button, ClickType type) {
        // Hotbar keys, middle-click cloning and drag sequences cannot pass a bulk display to vanilla.
        if (index >= 0 && index < ResonanceMenu.DISPLAYS) return;
        super.slotClicked(slot, index, button, type);
    }

    /** Bulk slots draw their exact-count tooltip below; suppress the normal item tooltip. */
    @Override protected void renderTooltip(GuiGraphics g,int mx,int my){
        var slot=getSlotUnderMouse();
        if(slot!=null&&slot.index>=0&&slot.index<ResonanceMenu.DISPLAYS)return;
        super.renderTooltip(g,mx,my);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        var slot = getSlotUnderMouse();
        if (slot != null && slot.index >= 0 && slot.index < ResonanceMenu.DISPLAYS) {
            var lines = new ArrayList<Component>();
            if (!slot.getItem().isEmpty()) lines.add(slot.getItem().getHoverName());
            lines.add(Component.translatable("gui.overload_sim.resonance.slot_count", menu.quantity(slot.index), menu.slotCapacity));
            lines.add(Component.translatable("gui.overload_sim.resonance."+(slot.index>=9?"output_hint":menu.legacyView?"legacy_hint":menu.portSlot>=0?"input_hint":"ports_readonly")));
            if(slot.index<6&&!menu.legacyView)lines.add(Component.translatable("gui.overload_sim.resonance.local_face."+slot.index));
            g.renderTooltip(font, lines, Optional.empty(), mx, my);
        } else if (mx>=leftPos+8&&mx<leftPos+192&&my>=topPos+42&&my<topPos+65){
            g.renderTooltip(font,List.of(Component.translatable("gui.overload_sim.resonance.status."+menu.status),Component.literal(menu.progress+"/"+menu.cycleTicks+" tick"),Component.literal(menu.spec),Component.literal(menu.recipe),Component.translatable("gui.overload_sim.resonance.cancel_hint")),Optional.empty(),mx,my);
        } else if(!optics&&mx>=leftPos+89&&mx<leftPos+111&&my>=topPos+113&&my<topPos+132){
            g.renderTooltip(font,Component.literal(menu.progress+"/"+menu.cycleTicks+" tick"),mx,my);
        } else if (fluidUnderMouse(mx,my)>=0) {
            boolean input = fluidUnderMouse(mx,my)==0;
            String name = input ? menu.inputFluid : menu.outputFluid;
            long amount = input ? menu.inputFluidAmount : menu.outputFluidAmount;
            g.renderTooltip(font, List.of(name.isEmpty() ? Component.translatable("gui.overload_sim.resonance.empty_fluid") : Component.literal(name),
                    Component.translatable("gui.overload_sim.resonance.fluid_capacity", amount,menu.tankCapacity),
                    Component.translatable("gui.overload_sim.resonance."+(input&&menu.portSlot<0?"ports_readonly":"fluid_hint"))), Optional.empty(), mx, my);
        }
    }
}
