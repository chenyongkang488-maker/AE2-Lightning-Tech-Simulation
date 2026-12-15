package dev.overloadsim.resonance;

import appeng.api.inventories.PlatformInventoryWrapper;
import appeng.api.stacks.GenericStack;
import appeng.helpers.InventoryAction;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.slot.AppEngSlot;
import com.moakiee.ae2lt.api.frequency.FrequencyBindingMenuHost;
import dev.overloadsim.ModContent;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/** Bulk slots are count-one displays. Only server transactions touch the real buffers. */
public final class ResonanceMenu extends AEBaseMenu implements FrequencyBindingMenuHost {
    public static final int INPUTS = 9;
    public static final int DISPLAYS = 18;
    public static final long SLOT_CAPACITY = 1_000_000;
    @GuiSync(30) public boolean formed;
    @GuiSync(31) public long power;
    @GuiSync(32) public int progress;
    @GuiSync(33) public int parallel;
    @GuiSync(34) public String recipe = "";
    @GuiSync(35) public String quantities = "";
    @GuiSync(36) public int frequency = -1;
    @GuiSync(38) public boolean eject;
    @GuiSync(39) public boolean networkExport;
    @GuiSync(40) public String inputFluid = "";
    @GuiSync(41) public long inputFluidAmount;
    @GuiSync(42) public String outputFluid = "";
    @GuiSync(43) public long outputFluidAmount;
    @GuiSync(44) public String buildFeedback = "";
    @GuiSync(45) public GenericStack inputFluidDisplay;
    @GuiSync(46) public GenericStack outputFluidDisplay;
    @GuiSync(47) public long laserThreshold=ResonanceChamberBlockEntity.LASER_THRESHOLD;
    @GuiSync(48) public int cycleTicks=2;
    @GuiSync(49) public int parallelLimit=ResonanceChamberBlockEntity.MAX_PARALLEL;
    @GuiSync(50) public int slotCapacity=ResonanceBuffer.LIMIT;
    @GuiSync(51) public int tankCapacity=ResonanceChamberBlockEntity.TANK_CAPACITY;
    @GuiSync(52) public int inputMask=63;
    @GuiSync(53) public boolean enabled=true;
    @GuiSync(54) public int speedMilli;
    @GuiSync(55) public String status="idle";
    @GuiSync(56) public String spec="";
    @GuiSync(57) public String powers="0,0,0,0,0,0";
    @GuiSync(58) public int portSlot=-1;
    @GuiSync(59) public boolean legacyView;
    @GuiSync(60) public boolean hasLegacy;
    private final int allowedPort;
    private final ResonanceChamberBlockEntity host;
    private final UUID hostIdentity;
    private final BlockPos frameAnchor;
    private final ItemStackHandler display = new ItemStackHandler(DISPLAYS);

    public static MenuType<ResonanceMenu> createType() {
        return MenuTypeBuilder.create(ResonanceMenu::new, ResonanceChamberBlockEntity.class)
                .withMenuTitle(h -> Component.translatable("block.overload_sim.laser_resonance_chamber"))
                .buildUnregistered(ModContent.id("laser_resonance_chamber"));
    }

    public ResonanceMenu(int id, Inventory inventory, ResonanceChamberBlockEntity host) {
        super(ResonanceContent.MENU.get(), id, inventory, host);
        this.host = host;
        hostIdentity = host.identity();
        frameAnchor = ResonanceMenuAccess.openingAnchor(host);
        allowedPort=host.portSlot(frameAnchor);portSlot=allowedPort;
        var wrapped = new PlatformInventoryWrapper(display);
        for (int i = 0; i < DISPLAYS; i++) {
            var slot = new AppEngSlot(wrapped, i) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public ItemStack remove(int amount) { return ItemStack.EMPTY; }
            };
            slot.setNotDraggable();
            slot.setHideAmount(true);
            addSlot(slot, i < INPUTS ? SlotSemantics.MACHINE_INPUT : SlotSemantics.MACHINE_OUTPUT);
        }
        createPlayerInventorySlots(inventory);
        registerClientAction("resonanceItem", Integer.class, action -> {
            if (action == null || action < 0 || action >= DISPLAYS * 3 || !validAction()) return;
            int slot=action/3;if(!canTransfer(slot))return;transferBulk(slot, action % 3);
        });
        // Old clients may still send the retired face action; it no longer changes automation.
        registerClientAction("resonanceSide", Integer.class, side -> {
            if(side==null||side<0||side>5||!controllerAction())return;
            host.setInput(net.minecraft.core.Direction.values()[side],(host.inputMask()&(1<<side))==0);broadcastChanges();
        });
        registerClientAction("resonanceRun",()->{if(controllerAction()){host.setEnabled(!host.enabled());broadcastChanges();}});
        registerClientAction("resonanceCancel",()->{if(controllerAction()){host.cancelBatch();broadcastChanges();}});
        registerClientAction("resonanceFluid", Integer.class, index -> {
            if(index==null||index<0||index>1||!validAction()||(allowedPort>=0?index!=0:index!=1))return;
            transferFluid(index);
        });
        registerClientAction("resonanceEject", () -> {
            if (!controllerAction()) return;
            host.setEject(!host.eject());
            broadcastChanges();
        });
        registerClientAction("resonanceNetwork", () -> {
            if (!controllerAction()) return;
            host.setNetworkExport(!host.networkExport());
            broadcastChanges();
        });
        registerClientAction("resonanceLegacy",()->{if(controllerAction()){legacyView=!legacyView;broadcastChanges();}});
        registerClientAction("resonanceBuild", () -> {
            if (!controllerAction() || !(getPlayer() instanceof ServerPlayer player)) return;
            var result = host.build(player);
            buildFeedback = Component.Serializer.toJson(result.message(), player.registryAccess());
            player.displayClientMessage(result.message(), false);
            broadcastChanges();
        });
    }

    public ResonanceChamberBlockEntity host() { return host; }
    public void requestItem(int slot, int mode) {
        if (slot >= 0 && slot < DISPLAYS && mode >= 0 && mode < 3) sendClientAction("resonanceItem", slot * 3 + mode);
    }
    public void toggleLegacy(){sendClientAction("resonanceLegacy");}
    public void toggleInput(int side){sendClientAction("resonanceSide",side);}
    public void toggleRunning(){sendClientAction("resonanceRun");}
    public void cancelBatch(){sendClientAction("resonanceCancel");}
    public long portPower(int side){try{return Long.parseLong(powers.split(",")[side]);}catch(RuntimeException e){return 0;}}
    public void requestFluid(int index) { sendClientAction("resonanceFluid", index); }
    public void toggleEject() { sendClientAction("resonanceEject"); }
    public void toggleNetworkExport() { sendClientAction("resonanceNetwork"); }
    public void autoBuild() { sendClientAction("resonanceBuild"); }

    /** Exact counts never enter ItemStack's normal network codec. The CSV is at most 197 characters. */
    public long quantity(int slot) {
        if (slot < 0 || slot >= DISPLAYS || quantities.length() > DISPLAYS * 11) return 0;
        var parts = quantities.split(",", -1);
        if (parts.length != DISPLAYS) return 0;
        try { return Math.clamp(Long.parseLong(parts[slot]), 0, Integer.MAX_VALUE); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private boolean controllerAction(){return allowedPort<0&&validAction();}
    private boolean canTransfer(int slot){return allowedPort>=0?slot==allowedPort:slot>=INPUTS||legacyView;}
    private boolean validAction() {
        return isServerSide() && getPlayer().containerMenu == this && stillValid(getPlayer());
    }

    @Override public boolean stillValid(Player player) {
        var level = host.getLevel();
        if (level == null || host.isRemoved() || player.level() != level) return false;
        if (level.isClientSide) return true;
        if (!player.isAlive() || player.isSpectator() || !host.identity().equals(hostIdentity)
                || !level.hasChunkAt(host.getBlockPos()) || level.getBlockEntity(host.getBlockPos()) != host) return false;
        return frameAnchor == null ? player.distanceToSqr(host.getBlockPos().getCenter()) <= 64
                : ResonanceMenuAccess.validateFrameAnchor(host, frameAnchor, player);
    }

    /** Deny vanilla/AE item routes into prototype displays, including forged drag and clone packets. */
    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (bulkSlot(slot) || isServerSide() && (player != getPlayer() || !validAction())) return;
        super.clicked(slot, button, type, player);
    }
    @Override public boolean canDragTo(Slot slot) { return !bulkSlot(slot.index) && super.canDragTo(slot); }
    @Override public void swapSlotContents(int first, int second) {
        if (bulkSlot(first) || bulkSlot(second) || isServerSide() && !validAction()) return;
        super.swapSlotContents(first, second);
    }
    @Override public void doAction(ServerPlayer player, InventoryAction action, int slot, long id) {
        if (bulkSlot(slot) || player != getPlayer() || !validAction()) return;
        super.doAction(player, action, slot, id);
    }
    @Override protected List<Slot> getQuickMoveDestinationSlots(ItemStack stack, boolean fromPlayer) {
        return List.of();
    }
    private static boolean bulkSlot(int slot) { return slot >= 0 && slot < DISPLAYS; }
    private ResonanceBuffer buffer(int slot) { return slot < INPUTS ? (legacyView?host.legacyInputs():host.inputs()) : host.outputs(); }
    private static int localSlot(int slot) { return slot % INPUTS; }

    private void transferFluid(int index) {
        var carried=getCarried();
        if(carried.isEmpty()||carried.getCount()>carried.getMaxStackSize())return;
        var tank=host.manualFluidHandler(index==1);
        // Passing no player makes standard container-and-stow reject a full inventory without dropping overflow.
        // Creative keeps the usual reusable-container semantics; that path does not stow a second item.
        var transferPlayer=getPlayer().getAbilities().instabuild?getPlayer():null;
        var inventory=new RangedWrapper(new InvWrapper(getPlayerInventory()),0,36);
        var result=index==0?FluidUtil.tryEmptyContainerAndStow(carried,tank,inventory,Integer.MAX_VALUE,transferPlayer,true)
                :net.neoforged.neoforge.fluids.FluidActionResult.FAILURE;
        if(!result.isSuccess())result=FluidUtil.tryFillContainerAndStow(carried,tank,inventory,Integer.MAX_VALUE,transferPlayer,true);
        if(result.isSuccess()){setCarried(result.getResult());host.saveChanges();broadcastChanges();}
    }

    /** mode 0 fills a legal cursor stack, mode 1 moves one item, mode 2 moves into ordinary inventory. */
    private void transferBulk(int slot, int mode) {
        var buffer = buffer(slot);
        int local = localSlot(slot);
        if (mode == 2) {
            moveToPlayer(buffer, local);
        } else {
            var carried = getCarried();
            if (!carried.isEmpty() && carried.getCount() > carried.getMaxStackSize()) return;
            if (slot < INPUTS && !legacyView && allowedPort>=0 && !carried.isEmpty()) {
                long accepted = buffer.insert(local, carried, mode == 1 ? 1 : carried.getCount(), false);
                if (accepted <= 0) return;
                carried.shrink((int) accepted);
                setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            } else {
                var prototype = buffer.prototype(local);
                if (prototype.isEmpty() || !carried.isEmpty() && !ItemStack.isSameItemSameComponents(carried, prototype)) return;
                int space = prototype.getMaxStackSize() - carried.getCount();
                if (space <= 0) return;
                var taken = buffer.extract(local, mode == 1 ? 1 : space, false);
                if (taken.isEmpty()) return;
                if (carried.isEmpty()) setCarried(taken);
                else { carried.grow(taken.getCount()); setCarried(carried); }
            }
        }
        host.saveChanges();
        broadcastChanges();
    }

    private int moveToPlayer(ResonanceBuffer buffer, int slot) {
        int total = 0;
        // There are only 36 ordinary player slots. Every offer is a normal, legal item stack.
        for (int attempt = 0; attempt < 36 && buffer.count(slot) > 0; attempt++) {
            var offered = buffer.extract(slot, Integer.MAX_VALUE, true);
            if (offered.isEmpty()) break;
            int before = offered.getCount();
            insertOrdinaryInventory(offered);
            int moved = before - offered.getCount();
            if (moved <= 0) break;
            buffer.debit(slot, moved);
            total += moved;
        }
        return total;
    }

    /** Explicit insertion also prevents creative Inventory.add from silently discarding a full offer. */
    private void insertOrdinaryInventory(ItemStack offered) {
        var inventory = getPlayerInventory();
        for (int pass = 0; pass < 2 && !offered.isEmpty(); pass++) {
            for (int i = 0; i < 36 && !offered.isEmpty(); i++) {
                var current = inventory.getItem(i);
                if (pass == 0 && (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, offered))) continue;
                if (pass == 1 && !current.isEmpty()) continue;
                int limit = Math.min(inventory.getMaxStackSize(), offered.getMaxStackSize());
                int amount = Math.min(offered.getCount(), Math.max(0, limit - current.getCount()));
                if (amount == 0) continue;
                if (current.isEmpty()) inventory.setItem(i, offered.copyWithCount(amount));
                else current.grow(amount);
                offered.shrink(amount);
                inventory.setChanged();
            }
        }
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (player != getPlayer() || !validAction() || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        if (bulkSlot(index)) {
            if(!canTransfer(index))return ItemStack.EMPTY;
            var prototype = buffer(index).prototype(localSlot(index));
            if (moveToPlayer(buffer(index), localSlot(index)) == 0) return ItemStack.EMPTY;
            host.saveChanges();
            broadcastChanges();
            return prototype;
        }
        var slot = slots.get(index);
        if (allowedPort<0||!isPlayerSideSlot(slot) || !slot.mayPickup(player) || !slot.hasItem()) return ItemStack.EMPTY;
        var source = slot.getItem();
        var original = source.copy();
        int remaining = source.getCount();
        remaining -= (int) host.inputs().insert(allowedPort, source, remaining, false);
        int moved = original.getCount() - remaining;
        if (moved <= 0) return ItemStack.EMPTY;
        source.shrink(moved);
        slot.set(source.isEmpty() ? ItemStack.EMPTY : source);
        slot.setChanged();
        host.saveChanges();
        broadcastChanges();
        return original;
    }

    @Override public void broadcastChanges() {
        if (isServerSide()) {
            portSlot=allowedPort;hasLegacy=!host.legacyInputs().empty();
            formed = host.formed();inputMask=host.inputMask();enabled=host.enabled();speedMilli=host.speedMilli();status=host.status();spec=host.spec();powers=java.util.Arrays.stream(host.powers()).mapToObj(Long::toString).collect(java.util.stream.Collectors.joining(","));
            power = host.currentPower();
            progress = host.progress();
            parallel = host.lastParallel();
            recipe = host.lastRecipe();
            frequency = host.getFrequencyId();
            eject = host.eject();
            networkExport = host.networkExport();
            var settings=ResonanceSettings.capture();
            laserThreshold=settings.laserThreshold();cycleTicks=host.cycleTicks();parallelLimit=settings.maxParallel();
            slotCapacity=settings.slotCapacity();tankCapacity=settings.tankCapacity();
            var csv = new StringBuilder(DISPLAYS * 11);
            for (int i = 0; i < DISPLAYS; i++) {
                if (i > 0) csv.append(',');
                int local=localSlot(i);boolean present=local<buffer(i).size();
                csv.append(present?Math.max(0,buffer(i).count(local)):0);
                display.setStackInSlot(i,present?buffer(i).prototype(local):ItemStack.EMPTY);
            }
            quantities = csv.toString();
            var input = host.fluidInput();
            var output = host.fluidOutput();
            inputFluid = input.isEmpty() ? "" : bounded(input.getHoverName().getString());
            outputFluid = output.isEmpty() ? "" : bounded(output.getHoverName().getString());
            inputFluidAmount = input.getAmount();
            outputFluidAmount = output.getAmount();
            inputFluidDisplay = GenericStack.fromFluidStack(input);
            outputFluidDisplay = GenericStack.fromFluidStack(output);
        }
        super.broadcastChanges();
    }

    private static String bounded(String value) { return value.substring(0, Math.min(value.length(), 160)); }
}
