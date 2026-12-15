package dev.overloadsim.resonance;

import dev.overloadsim.core.BeamTrace;

import appeng.api.config.Actionable;
import appeng.api.networking.*;
import appeng.api.networking.security.*;
import appeng.api.orientation.BlockOrientation;
import appeng.api.stacks.*;
import appeng.api.util.AECableType;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import appeng.util.SettingsFrom;
import com.moakiee.ae2lt.api.frequency.*;
import dev.overloadsim.compat.FrequencyBindingLifecycle;
import dev.overloadsim.construction.AutomaticConstruction;
import dev.overloadsim.core.ResonanceLease;
import dev.overloadsim.laser.LaserLightManager;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.*;

/** Server authority: no FE/lightning debit, valid laser ticks and an atomic material transaction. */
public final class ResonanceChamberBlockEntity extends AENetworkedBlockEntity implements IActionHost,FrequencyBindingHost {
    public static final long LASER_THRESHOLD=1_000_000_000L;
    public static final int TANK_CAPACITY=1_024_000_000,MAX_PARALLEL=1,RECEIPT_LEASE=22;
    public static final int AUTOMATIC_OUTPUT_LIMIT=Integer.MAX_VALUE;
    private UUID identity=UUID.randomUUID();
    private final FrequencyBindingAccess frequency=FrequencyApi.createBinding(this);
    private final ResonanceBuffer inputs=new ResonanceBuffer(6,this::changed),outputs=new ResonanceBuffer(this::changed);
    private final ResonanceBuffer legacyInputs=new ResonanceBuffer(this::changed);
    private boolean legacyBatch;
    private final FluidTank inputTank=createTank();
    private final FluidTank outputTank=createTank();
    private final Object resonanceVisualToken=new Object();
    private final ResonanceLease laserLease=new ResonanceLease();
    private long[] visualPowers=new long[6];
    private int inputMask=63,speedMilli;
    private boolean enabled=true;
    private String status="idle",spec="";
    private long lastTick=Long.MIN_VALUE;
    private boolean claimed,visualFormed,dirty=true,loading,frequencyUnloading,eject,networkExport;
    private boolean exporting,deferredRemoval,replacementDropEmitted;
    private long power,revision,selectionRevision=-1,dropPreparedTick=Long.MIN_VALUE;
    private long visualLaserThreshold=LASER_THRESHOLD;
    private ResonanceSettings selectedSettings;

    private ResonanceBatch pending;
    private int progress,lastParallel;
    private String lastRecipe="";
    public ResonanceChamberBlockEntity(BlockPos position,BlockState state){super(ResonanceContent.CONTROLLER_ENTITY.get(),position,state);inputs.reservations(slot->this.pending==null||legacyBatch?0:this.pending.reserved(slot));legacyInputs.reservations(slot->this.pending==null||!legacyBatch?0:this.pending.reserved(slot));getMainNode().setIdlePowerUsage(0).setFlags(GridFlags.REQUIRE_CHANNEL);}
    public UUID identity(){return identity;}
    public Direction facing(){return getBlockState().getValue(ResonanceChamberBlock.FACING);}
    public BlockPos center(){return worldPosition.relative(facing().getOpposite(),3).above(3);}
    public BlockPos receiver(){return worldPosition.relative(facing().getOpposite(),6).above(3);}
    public Map<BlockPos,BlockState> template(){return ResonanceStructure.template(worldPosition,facing());}
    public ResonanceBuffer inputs(){return inputs;}
    public ResonanceBuffer legacyInputs(){return legacyInputs;}
    private ResonanceBuffer batchInputs(){return legacyBatch?legacyInputs:inputs;}
    public Direction portFace(int slot){return switch(slot){case 0->Direction.DOWN;case 1->Direction.UP;case 2->facing();case 3->facing().getOpposite();case 4->facing().getCounterClockWise();case 5->facing().getClockWise();default->throw new IllegalArgumentException("port slot");};}
    public int portSlot(BlockPos position){for(int i=0;i<6;i++)if(port(portFace(i)).equals(position))return i;return -1;}
    public ResonanceBuffer outputs(){return outputs;}
    public FluidStack fluidInput(){return inputTank.getFluid().copy();}
    public FluidStack fluidOutput(){return outputTank.getFluid().copy();}
    public boolean structureClaimed(){return claimed;}
    public boolean formed(){return level!=null&&!isRemoved()&&(level.isClientSide?visualFormed:claimed&&loaded()&&level.getBlockEntity(worldPosition)==this);}
    public long currentPower(){return Arrays.stream(powers()).sum();}
    public int progress(){return progress;}
    public long laserThreshold(){return level!=null&&level.isClientSide?visualLaserThreshold:ResonanceSettings.capture().laserThreshold();}
    public int cycleTicks(){return pending==null?400:pending.duration;}
    public int parallelLimit(){return ResonanceSettings.capture().maxParallel();}
    public int slotCapacity(){return ResonanceSettings.slotLimit();}
    public int tankCapacity(){return ResonanceSettings.tankLimit();}
    public boolean working(){return formed()&&"working".equals(status);}
    private FluidTank createTank(){return new FluidTank(TANK_CAPACITY){
        @Override public int getCapacity(){return tankCapacity();}
        @Override public int fill(FluidStack resource,FluidAction action){
            int free=Math.max(0,getCapacity()-getFluidAmount());if(free==0||resource.isEmpty())return 0;
            setCapacity(getCapacity());return super.fill(resource.copyWithAmount(Math.min(free,resource.getAmount())),action);
        }
        @Override protected void onContentsChanged(){changed();}
    };}
    public int lastParallel(){return lastParallel;}
    public String lastRecipe(){return lastRecipe;}
    /** Legacy integration methods: controller automation now has fixed input/output buffers on every face. */
    @Deprecated public int sideMode(Direction side){return 3;}
    @Deprecated public void setSideMode(Direction side,int mode){}
    public boolean eject(){return eject;}
    public void setEject(boolean value){eject=value;sync();}
    public boolean networkExport(){return networkExport;}
    public void setNetworkExport(boolean value){networkExport=value;sync();}
    private void changed(){if(!loading){revision++;selectionRevision=-1;if(!isRemoved())sync();}}
    public void sync(){saveChanges();markForClientUpdate();}
    public void markStructureDirty(){dirty=true;}
    public boolean loaded(){
        if(level==null)return false;var positions=List.of(ResonanceStructure.position(worldPosition,facing(),0,0,0),ResonanceStructure.position(worldPosition,facing(),6,0,0),ResonanceStructure.position(worldPosition,facing(),0,0,6),ResonanceStructure.position(worldPosition,facing(),6,0,6));
        for(var position:positions)if(!level.hasChunkAt(position))return false;return true;
    }
    private boolean occupied(BlockPos position){return dev.overloadsim.workstation.WorkstationStructureIndex.occupiedByOther(level,position,this)||ResonanceStructureIndex.occupiedByOther(level,position,this)||dev.overloadsim.laser.LaserStructureIndex.occupiedByOther(level,position,this)||dev.overloadsim.multiblock.SimulationStructureIndex.occupiedByOther(level,position,this);}
    private boolean legacyParts;
    private int visualTier;

    /** The pinned batch owns this choice even while disabled or after a recipe reload. */
    public int targetTier(){
        if(level!=null&&level.isClientSide)return visualTier;
        if(pending==null||pending.unresolved()||pending.results.isEmpty())return 0;
        var result=pending.results.getFirst();
        return result.is(ResonanceContent.T1.get())?1:result.is(ResonanceContent.T2.get())?2:result.is(ResonanceContent.T3.get())?3:0;
    }

    public void checkStructure(){
        if(level==null||level.isClientSide||isRemoved())return;dirty=false;legacyParts=false;
        var cells=template();
        for(var entry:cells.entrySet()){
            var pos=entry.getKey();var expected=entry.getValue();
            if(!level.hasChunkAt(pos)||occupied(pos)){invalidateStructure();return;}
            var current=level.getBlockState(pos);
            if(expected.isAir()?!LaserLightManager.isBeamAir(current):!ResonanceStructure.matches(expected,current)||pos.equals(worldPosition)&&current.getValue(ResonanceChamberBlock.FACING)!=facing()){
                legacyParts=current.is(dev.overloadsim.laser.LaserContent.FRAME.get())
                        ||current.is(dev.overloadsim.laser.LaserContent.GLASS.get())
                        ||current.is(dev.overloadsim.laser.LaserContent.PORT.get());
                invalidateStructure();return;
            }
        }
        if(!claimed){claimed=true;if(!ResonanceStructureIndex.bind(this,template().keySet())){claimed=false;return;}setFormedStates(true);sync();}
    }
    public void invalidateStructure(){
        boolean previous=claimed;claimed=false;ResonanceStructureIndex.release(this);selectionRevision=-1;power=0;speedMilli=0;laserLease.clear();status=legacyParts?"replace_parts":"unformed";
        if(previous){setFormedStates(false);sync();}
    }
    private void setFormedStates(boolean value){
        if(level==null||level.isClientSide||!level.hasChunkAt(worldPosition))return;var state=level.getBlockState(worldPosition);if(state.is(ResonanceContent.CONTROLLER.get())&&state.getValue(ResonanceChamberBlock.FORMED)!=value)level.setBlock(worldPosition,state.setValue(ResonanceChamberBlock.FORMED,value),3);
    }
    /** incoming is beam TRAVEL direction. Exterior back-wall entry travels toward controller facing. */
    private record LaserSource(BlockPos source,UUID identity){}
    public BlockPos port(Direction face){return center().relative(face,3);}
    public boolean enabled(){return enabled;}
    public void setEnabled(boolean value){enabled=value;if(!value)laserLease.clear();sync();}
    public int inputMask(){return inputMask;}
    public void setInput(Direction face,boolean value){if(value)inputMask|=1<<face.ordinal();else{inputMask&=~(1<<face.ordinal());laserLease.clear(face.ordinal());}sync();}
    public void cancelBatch(){pending=null;legacyBatch=false;progress=0;speedMilli=0;enabled=false;laserLease.clear();status="disabled";sync();}
    public ResonanceBatch batch(){return pending;}
    public int speedMilli(){return speedMilli;}
    public String status(){return status;}
    public String spec(){return spec;}
    public long[] powers(){return level==null||!formed()?new long[6]:level.isClientSide?visualPowers.clone():laserLease.powers(level.getGameTime());}
    public boolean receiveLaserAt(BlockPos position,Direction incoming,long strength,long tick,BlockPos source,UUID sourceIdentity,boolean refresh){
        checkStructure();if(!formed())return false;
        for(var face:Direction.values())if(port(face).equals(position)&&incoming==face.getOpposite()&&(inputMask&(1<<face.ordinal()))!=0){
            if(!enabled)return true;
            var key=new LaserSource(source==null?position.immutable():source.immutable(),sourceIdentity==null?new UUID(0,0):sourceIdentity);
            boolean accepted=refresh?laserLease.refresh(face.ordinal(),key,strength,tick,level.getGameTime()):laserLease.receive(face.ordinal(),key,strength,tick,level.getGameTime());
            if(accepted)markForClientUpdate();return accepted;
        }return false;
    }
    public void releaseLaserAt(BlockPos position,BlockPos source,UUID sourceIdentity){
        for(var face:Direction.values())if(port(face).equals(position)){laserLease.release(face.ordinal(),new LaserSource(source==null?position.immutable():source.immutable(),sourceIdentity==null?new UUID(0,0):sourceIdentity));markForClientUpdate();}
    }
    public AutomaticConstruction.Result build(ServerPlayer player){
        if(level==null||level.isClientSide||isRemoved()||player.level()!=level||player.distanceToSqr(worldPosition.getCenter())>64)return failure("unavailable");
        checkStructure();if(formed())return new AutomaticConstruction.Result(true,0,"already_formed",List.of());
        var captured=identity;var state=getBlockState();var cells=template();
        var plan=new AutomaticConstruction.Plan(cells,()->!isRemoved()&&identity.equals(captured)&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this&&level.getBlockState(worldPosition).equals(state)&&cells.keySet().stream().noneMatch(this::occupied));
        var result=AutomaticConstruction.build(player,this,plan,getMainNode().isActive()?getMainNode().getGrid():null);if(result.successful())checkStructure();return result;
    }
    private static AutomaticConstruction.Result failure(String reason){return new AutomaticConstruction.Result(false,0,reason,List.of());}
    public void tick(){
        if(level==null||level.isClientSide||isRemoved()||exporting||lastTick==level.getGameTime())return;lastTick=level.getGameTime();frequency.serverTick();
        if(dirty||level.getGameTime()%20==0)checkStructure();
        speedMilli=0;
        if(!formed()){status=legacyParts?"replace_parts":"unformed";markForClientUpdate();return;}
        if(!enabled){status="disabled";exportOutputs(ResonanceSettings.capture());markForClientUpdate();return;}
        if(pending==null){
            status="idle";spec="";
            var entries=level.getRecipeManager().getAllRecipesFor(ResonanceContent.RECIPE_TYPE.get()).stream().sorted(Comparator.<net.minecraft.world.item.crafting.RecipeHolder<ResonanceRecipe>>comparingInt(h->h.value().priority()).reversed().thenComparing(Comparator.comparingInt((net.minecraft.world.item.crafting.RecipeHolder<ResonanceRecipe> h)->h.value().axisRatios().size()).reversed()).thenComparing(h->h.id().toString())).toList();
            for(var entry:entries){var recipe=entry.value();var candidate=ResonanceBatch.plan(entry.id(),recipe,inputs,outputs,fluidInput(),fluidOutput());if(candidate==null){if(status.equals("idle")&&recipe.inputs().size()>6&&recipe.minimumMaterialSlots()>6)status="input_capacity";continue;}
                spec=recipe.axisRatios()+" · "+recipe.basePower()+" FE";var match=recipe.match(powers());status=match.reason();
                if(match.valid()){legacyBatch=false;pending=candidate;lastRecipe=entry.id().toString();break;}
            }
        }
        if(pending!=null){
            spec=Arrays.toString(pending.ratios)+" · "+pending.basePower+" FE";
            if(pending.unresolved())status="missing_output";
            else if(!pending.inputsMatch(batchInputs(),fluidInput()))status="inputs_changed";
            else if(!pending.fits(outputs,fluidOutput()))status="outputs_full";
            else{var match=pending.match(powers());status=match.reason();
                if(match.valid()){status="working";speedMilli=match.speedMilli();pending.work=Math.min(pending.duration*1000,pending.work+speedMilli);progress=pending.work/1000;
                    if(pending.work>=pending.duration*1000)commit();
                }
            }
        }
        exportOutputs(ResonanceSettings.capture());saveChanges();markForClientUpdate();
    }
    private void commit(){
        checkStructure();var batch=pending;
        if(batch==null||!formed()||!enabled||!batch.match(powers()).valid()||!batch.inputsMatch(batchInputs(),fluidInput())||!batch.fits(outputs,fluidOutput()))return;
        var activeInputs=batchInputs();var nextInputs=activeInputs.copy();var nextOutputs=outputs.copy();
        for(int i=0;i<nextInputs.size();i++)nextInputs.debit(i,batch.debit[i]);for(var item:batch.results)nextOutputs.insert(item,item.getCount(),false);
        var in=fluidInput();in.shrink(batch.inputFluid.getAmount());var out=batch.resultFluid.isEmpty()?fluidOutput():batch.resultFluid.copyWithAmount(fluidOutput().getAmount()+batch.resultFluid.getAmount());
        loading=true;try{activeInputs.replace(nextInputs);outputs.replace(nextOutputs);inputTank.setFluid(in);outputTank.setFluid(out);pending=null;legacyBatch=false;progress=0;lastParallel=1;}finally{loading=false;}changed();
    }
    public IItemHandler automation(Direction side){return new IItemHandler(){
        private void check(int slot){if(slot<0||slot>=9)throw new IllegalArgumentException("resonance output slot");}
        private boolean alive(){return formed()&&level.getBlockEntity(worldPosition)==ResonanceChamberBlockEntity.this;}
        @Override public int getSlots(){return 9;}
        @Override public ItemStack getStackInSlot(int slot){check(slot);return alive()?outputs.extract(slot,64,true):ItemStack.EMPTY;}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){check(slot);return stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){check(slot);return alive()?outputs.extract(slot,amount,simulate):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){check(slot);return slotCapacity();}
        @Override public boolean isItemValid(int slot,ItemStack stack){check(slot);return false;}
    };}
    public IFluidHandler fluidAutomation(Direction side){return new IFluidHandler(){
        private void check(int tank){if(tank!=0)throw new IllegalArgumentException("resonance output tank");}
        @Override public int getTanks(){return 1;}
        @Override public FluidStack getFluidInTank(int tank){check(tank);return formed()?fluidOutput():FluidStack.EMPTY;}
        @Override public int getTankCapacity(int tank){check(tank);return tankCapacity();}
        @Override public boolean isFluidValid(int tank,FluidStack fluid){check(tank);return false;}
        @Override public int fill(FluidStack fluid,FluidAction action){return 0;}
        @Override public FluidStack drain(FluidStack fluid,FluidAction action){return !formed()?FluidStack.EMPTY:outputTank.drain(fluid,action);}
        @Override public FluidStack drain(int amount,FluidAction action){return !formed()?FluidStack.EMPTY:outputTank.drain(amount,action);}
    };}
    /** Menu access bypasses automation sides; the product tank remains extraction-only. */
    public IFluidHandler manualFluidHandler(boolean output){return new IFluidHandler(){
        private FluidTank tank(){return output?outputTank:inputTank;}
        private boolean available(){return level!=null&&!level.isClientSide&&!isRemoved()&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==ResonanceChamberBlockEntity.this;}
        private int availableAmount(){return Math.max(0,tank().getFluidAmount()-(!output&&pending!=null?pending.inputFluid.getAmount():0));}
        private void check(int index){if(index!=0)throw new IllegalArgumentException("manual fluid slot");}
        @Override public int getTanks(){return 1;}
        @Override public FluidStack getFluidInTank(int index){check(index);return tank().getFluid().copy();}
        @Override public int getTankCapacity(int index){check(index);return tankCapacity();}
        @Override public boolean isFluidValid(int index,FluidStack fluid){check(index);return !output;}
        @Override public int fill(FluidStack fluid,FluidAction action){return output||!available()?0:tank().fill(fluid,action);}
        @Override public FluidStack drain(FluidStack fluid,FluidAction action){if(!available()||!FluidStack.isSameFluidSameComponents(tank().getFluid(),fluid))return FluidStack.EMPTY;return tank().drain(fluid.copyWithAmount(Math.min(fluid.getAmount(),availableAmount())),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return available()?tank().drain(Math.min(amount,availableAmount()),action):FluidStack.EMPTY;}
    };}
    private void exportOutputs(ResonanceSettings settings){
        if(exporting||!formed())return;var exportIdentity=identity;int budget=settings.itemExportLimit(),fluidBudget=settings.fluidExportLimit();
        if(networkExport&&getMainNode().isActive()&&getMainNode().getGrid()!=null){var storage=getMainNode().getGrid().getStorageService().getInventory();var source=IActionSource.ofMachine(this);
            if(!exportAlive(exportIdentity))return;
            for(int slot=0;slot<9&&budget>0;slot++){
                int amount=Math.min(budget,outputs.count(slot));if(amount==0)continue;
                var prototype=outputs.prototype(slot);outputs.debit(slot,amount);
                long accepted;exporting=true;
                try{accepted=Math.clamp(storage.insert(AEItemKey.of(prototype),amount,Actionable.MODULATE,source),0L,amount);restoreOutput(exportIdentity,slot,prototype,amount-accepted);}
                finally{finishOutputTransfer();}
                if(!exportAlive(exportIdentity))return;budget-=(int)accepted;
            }
            var fluid=outputTank.drain(fluidBudget,IFluidHandler.FluidAction.EXECUTE);
            if(!fluid.isEmpty()){
                int accepted;exporting=true;
                try{accepted=(int)Math.clamp(storage.insert(AEFluidKey.of(fluid),fluid.getAmount(),Actionable.MODULATE,source),0L,fluid.getAmount());if(accepted<fluid.getAmount())restoreFluidOutput(fluid.copyWithAmount(fluid.getAmount()-accepted));}
                finally{finishOutputTransfer();}
                if(!exportAlive(exportIdentity))return;fluidBudget-=accepted;
            }
        }
        if(!eject)return;
        for(var side:Direction.values()){if(!level.hasChunkAt(worldPosition.relative(side)))continue;
            var target=level.getCapability(Capabilities.ItemHandler.BLOCK,worldPosition.relative(side),side.getOpposite());
            if(!exportAlive(exportIdentity))return;
            if(target!=null)for(int slot=0;slot<9&&budget>0;slot++){
                int amount=Math.min(budget,outputs.count(slot));if(amount==0)continue;
                var prototype=outputs.prototype(slot);outputs.debit(slot,amount);
                int accepted;exporting=true;
                try{accepted=insertOutputStacked(exportIdentity,target,prototype,amount);restoreOutput(exportIdentity,slot,prototype,amount-accepted);}
                finally{finishOutputTransfer();}
                if(!exportAlive(exportIdentity))return;budget-=accepted;
            }
            if(fluidBudget>0){
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,worldPosition.relative(side),side.getOpposite());if(!exportAlive(exportIdentity))return;
                if(tank!=null){var fluid=outputTank.drain(fluidBudget,IFluidHandler.FluidAction.EXECUTE);if(!fluid.isEmpty()){
                    int accepted;exporting=true;
                    try{accepted=Math.clamp(tank.fill(fluid,IFluidHandler.FluidAction.EXECUTE),0,fluid.getAmount());if(accepted<fluid.getAmount())restoreFluidOutput(fluid.copyWithAmount(fluid.getAmount()-accepted));}
                    finally{finishOutputTransfer();}
                    if(!exportAlive(exportIdentity))return;fluidBudget-=accepted;
                }}
            }
        }
    }
    private int insertOutputStacked(UUID expected,IItemHandler target,ItemStack prototype,int amount){
        int remaining=amount,slots=target.getSlots();
        // Native handlers decide how much fits, including bulk storage. Vanilla
        // handlers split this transient offer into their legal per-slot stacks.
        for(int pass=0;pass<2;pass++)for(int slot=0;slot<slots&&remaining>0;slot++){
            if(!exportAlive(expected))return amount-remaining;
            var current=target.getStackInSlot(slot);
            if(!exportAlive(expected))return amount-remaining;
            if(pass==0?!ItemStack.isSameItemSameComponents(current,prototype):!current.isEmpty())continue;
            var left=target.insertItem(slot,prototype.copyWithCount(remaining),false);
            remaining=Math.clamp(left.getCount(),0,remaining);
            // An insert callback can remove the controller. Stop before offering
            // another slot so the reserved remainder only enters its packed drop.
            if(!exportAlive(expected))return amount-remaining;
        }
        return amount-remaining;
    }
    private boolean exportAlive(UUID expected){return level!=null&&!isRemoved()&&identity.equals(expected)&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this&&formed();}
    private void restoreOutput(UUID expected,int slot,ItemStack prototype,long amount){if(amount<=0)return;if(!identity.equals(expected)||!deferredRemoval&&(isRemoved()||level.getBlockEntity(worldPosition)!=this)){Block.popResource(level,worldPosition,prototype.copyWithCount((int)amount));return;}outputs.restore(slot,prototype,amount);}
    private void restoreFluidOutput(FluidStack fluid){
        // The outbound drain reserves this exact room. A removed controller still owns
        // its old tank until finishOutputTransfer creates the sole inventory snapshot.
        var existing=outputTank.getFluid();long restored=(long)existing.getAmount()+fluid.getAmount();
        if(restored>Integer.MAX_VALUE||!existing.isEmpty()&&!FluidStack.isSameFluidSameComponents(existing,fluid))throw new IllegalStateException("resonance output fluid reservation was changed during transfer");
        outputTank.setFluid(fluid.copyWithAmount((int)restored));
    }
    private void finishOutputTransfer(){
        exporting=false;
        if(deferredRemoval){deferredRemoval=false;if(level!=null&&!frequencyUnloading&&(isRemoved()||level.getBlockEntity(worldPosition)!=this))emitReplacementDrop();}
    }
    public CompoundTag saveMachine(HolderLookup.Provider registries){
        var tag=new CompoundTag();tag.putUUID("Identity",identity);tag.putInt("InputLayoutVersion",2);tag.putBoolean("LegacyBatch",legacyBatch);tag.put("LegacyInputs",legacyInputs.save(registries));tag.put("Inputs",inputs.save(registries));tag.put("Outputs",outputs.save(registries));
        var input=new CompoundTag();var output=new CompoundTag();inputTank.writeToNBT(registries,input);outputTank.writeToNBT(registries,output);tag.put("InputFluid",input);tag.put("OutputFluid",output);
        tag.putBoolean("Eject",eject);tag.putBoolean("NetworkExport",networkExport);tag.putInt("LastParallel",lastParallel);tag.putString("LastRecipe",lastRecipe);tag.putBoolean("Enabled",enabled);tag.putInt("InputMask",inputMask);if(pending!=null)tag.put("Batch",pending.save(registries));return tag;
    }
    public void loadMachine(CompoundTag tag,HolderLookup.Provider registries){loading=true;try{if(tag.hasUUID("Identity"))identity=tag.getUUID("Identity");boolean old=!tag.contains("InputLayoutVersion");inputs.load(old?new CompoundTag():tag.getCompound("Inputs"),registries);legacyInputs.load(tag.getCompound(old?"Inputs":"LegacyInputs"),registries);legacyBatch=old||tag.getBoolean("LegacyBatch");outputs.load(tag.getCompound("Outputs"),registries);inputTank.readFromNBT(registries,tag.getCompound("InputFluid"));outputTank.readFromNBT(registries,tag.getCompound("OutputFluid"));eject=tag.getBoolean("Eject");networkExport=tag.getBoolean("NetworkExport");lastParallel=Math.max(0,tag.getInt("LastParallel"));lastRecipe=tag.getString("LastRecipe");}finally{loading=false;}dirty=true;pending=tag.contains("Batch")?ResonanceBatch.load(tag.getCompound("Batch"),registries):null;progress=pending==null?0:pending.work/1000;enabled=!tag.contains("Enabled")||tag.getBoolean("Enabled");inputMask=tag.contains("InputMask")?tag.getInt("InputMask")&63:63;power=0;speedMilli=0;laserLease.clear();selectionRevision=-1;revision++;}
    @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);frequency.save(tag);tag.put("Resonance",saveMachine(registries));}
    @Override public void loadTag(CompoundTag tag,HolderLookup.Provider registries){super.loadTag(tag,registries);frequency.load(tag);loadMachine(tag.getCompound("Resonance"),registries);}
    @Override protected void writeToStream(RegistryFriendlyByteBuf data){super.writeToStream(data);
        if (BeamTrace.ENABLED && level != null)
            BeamTrace.record("chamber-send", level.getGameTime(), worldPosition, currentPower(), 0, (int) java.util.Arrays.stream(powers()).filter(p -> p > 0).count());
        data.writeBoolean(formed());data.writeVarLong(currentPower());data.writeVarInt(progress);data.writeVarInt(lastParallel);data.writeUtf(lastRecipe);for(int slot=0;slot<6;slot++){ItemStack.OPTIONAL_STREAM_CODEC.encode(data,inputs.prototype(slot));data.writeVarInt(inputs.count(slot));}data.writeVarLong(laserThreshold());for(long value:powers())data.writeVarLong(value);data.writeVarInt(inputMask);data.writeBoolean(enabled);data.writeVarInt(speedMilli);data.writeUtf(status);data.writeByte(targetTier());}
    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean modelChanged = super.readFromStream(data);
        boolean oldFormed = visualFormed;
        visualFormed = data.readBoolean();
        power = Math.max(0, data.readVarLong());
        progress = Math.clamp(data.readVarInt(), 0, 1_000_000);
        lastParallel = Math.max(0, data.readVarInt());
        lastRecipe = data.readUtf();
        var next = new ResonanceBuffer(6, () -> {});
        for (int slot = 0; slot < 6; slot++) {
            var stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(data);
            int count = Math.max(0, data.readVarInt());
            if (!stack.isEmpty()) next.restore(slot, stack, count);
        }
        visualLaserThreshold = Math.max(0, data.readVarLong());
        long[] incoming = new long[6];
        for (int i = 0; i < incoming.length; i++) incoming[i] = Math.max(0, data.readVarLong());
        inputMask = data.readVarInt() & 63;
        enabled = data.readBoolean();
        speedMilli = data.readVarInt();
        status = data.readUtf();
        visualTier = data.readUnsignedByte();
        visualPowers = incoming;
        loading = true;
        try { inputs.replace(next); } finally { loading = false; }
        publishMenuAnchors();
        if (BeamTrace.ENABLED && level != null)
            BeamTrace.record("chamber-receive", level.getGameTime(), worldPosition, power, 0, (int) java.util.Arrays.stream(visualPowers).filter(p -> p > 0).count());
        return modelChanged || oldFormed != visualFormed;
    }
    @Override protected void saveVisualState(CompoundTag tag){super.saveVisualState(tag);tag.putBoolean("Formed",formed());tag.putLong("Power",currentPower());tag.putLong("LaserThreshold",laserThreshold());tag.putInt("Progress",progress);tag.putLongArray("Powers",powers());tag.putInt("InputMask",inputMask);tag.putBoolean("Enabled",enabled);tag.putString("Status",status);tag.putInt("TargetTier",targetTier());tag.putInt("Speed",speedMilli);if(level!=null)tag.put("Inputs",inputs.save(level.registryAccess()));}
    @Override protected void loadVisualState(CompoundTag tag){super.loadVisualState(tag);visualFormed=tag.getBoolean("Formed");power=Math.max(0,tag.getLong("Power"));visualLaserThreshold=tag.contains("LaserThreshold")?Math.max(0,tag.getLong("LaserThreshold")):LASER_THRESHOLD;progress=Math.clamp(tag.getInt("Progress"),0,1_000_000);var values=tag.getLongArray("Powers");visualPowers=values.length==6?values:new long[6];inputMask=tag.contains("InputMask")?tag.getInt("InputMask")&63:63;enabled=!tag.contains("Enabled")||tag.getBoolean("Enabled");status=tag.getString("Status");visualTier=tag.getInt("TargetTier");speedMilli=tag.getInt("Speed");if(level!=null)inputs.load(tag.getCompound("Inputs"),level.registryAccess());publishMenuAnchors();}
    private void publishMenuAnchors(){if(level!=null&&level.isClientSide){ResonanceMenuAnchors.publish(this);publishResonanceVisuals();}}
    public void publishResonanceVisuals(){ResonanceShellVisuals.publish(this,resonanceVisualToken);}
    public boolean resonanceVisualsVisible(){return ResonanceShellVisuals.visible(this);}
    public boolean suppressControllerDrop(){if(replacementDropEmitted)return true;if(exporting){deferredRemoval=true;return true;}return false;}
    public void markDropPrepared(){if(exporting){deferredRemoval=true;return;}dropPreparedTick=level==null?Long.MIN_VALUE:level.getGameTime();}
    public void preserveOnReplacement(){if(level==null||level.isClientSide)return;if(exporting){deferredRemoval=true;return;}if(replacementDropEmitted||dropPreparedTick==level.getGameTime()||inputs.empty()&&legacyInputs.empty()&&outputs.empty()&&inputTank.isEmpty()&&outputTank.isEmpty())return;emitReplacementDrop();}
    private void emitReplacementDrop(){if(level==null||level.isClientSide||replacementDropEmitted)return;replacementDropEmitted=true;var stack=new ItemStack(ResonanceContent.CONTROLLER_ITEM.get());var tag=new CompoundTag();tag.put("Resonance",saveMachine(level.registryAccess()));stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));Block.popResource(level,worldPosition,stack);}
    @Override public void onLoad(){frequencyUnloading=false;super.onLoad();if(level!=null&&!level.isClientSide)checkStructure();publishMenuAnchors();}
    @Override public AENetworkedBlockEntity getFrequencyBindingBlockEntity(){return this;}
    @Override public FrequencyBindingAccess getFrequencyBindingAccess(){return frequency;}
    @Override public void saveFrequencyBindingChanges(){saveChanges();}
    @Override public void markFrequencyBindingForUpdate(){markForClientUpdate();}
    @Override public void onMainNodeStateChanged(IGridNodeListener.State reason){frequency.onMainNodeStateChanged(reason);}
    @Override public void onReady(){super.onReady();frequency.onReady();}
    @Override public void setRemoved(){ResonanceShellVisuals.remove(this,resonanceVisualToken);ResonanceMenuAnchors.remove(this);if(exporting&&!frequencyUnloading)deferredRemoval=true;if(!frequencyUnloading)frequency.setRemoved();ResonanceStructureIndex.release(this);claimed=false;power=0;laserLease.clear();super.setRemoved();}
    @Override public void onChunkUnloaded(){ResonanceShellVisuals.remove(this,resonanceVisualToken);ResonanceMenuAnchors.remove(this);frequencyUnloading=true;FrequencyBindingLifecycle.chunkUnloaded(frequency);ResonanceStructureIndex.release(this);claimed=false;power=0;laserLease.clear();super.onChunkUnloaded();}
    @Override public void clearRemoved(){frequencyUnloading=false;replacementDropEmitted=false;deferredRemoval=false;super.clearRemoved();frequency.clearRemoved();dirty=true;}
    @Override public void exportSettings(SettingsFrom mode,DataComponentMap.Builder builder,Player player){super.exportSettings(mode,builder,player);frequency.exportMemorySettings(mode,builder,tag->{});}
    @Override public void importSettings(SettingsFrom mode,DataComponentMap settings,Player player){super.importSettings(mode,settings,player);frequency.importMemorySettings(mode,settings,tag->{});}
    @Override public IGridNode getActionableNode(){return getMainNode().getNode();}
    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation){return EnumSet.allOf(Direction.class);}
    @Override public AECableType getCableConnectionType(Direction direction){return AECableType.SMART;}
    @Override protected Item getItemFromBlockEntity(){return ResonanceContent.CONTROLLER_ITEM.get();}
}
