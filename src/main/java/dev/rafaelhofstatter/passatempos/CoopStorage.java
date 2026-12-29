package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;

import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;

final class CoopStorage extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int[] SLOTS = java.util.stream.IntStream.range(0,9).toArray();
    private static final int[] NONE = {};
    private NonNullList<ItemStack> items = NonNullList.withSize(9,ItemStack.EMPTY);
    final Map<Integer,UUID> herd = new HashMap<>();
    UUID farm;
    String label = "";
    int number;
    int reach; // Barn supply upgrades.
    long dined = Long.MIN_VALUE; // Last night the gnomes looked for dinner.
    long supplied = Long.MIN_VALUE; // Last day a barn filled this feeder.
    long entryUntil; // Short-lived request from a returning hen, never persisted.
    final Map<UUID,String> status = new HashMap<>();
    int work; // Eighths of an ore the gnomes still owe.
    CoopStorage(BlockPos pos, BlockState state) { this(COOP_TYPE.get(),pos,state); }
    CoopStorage(net.minecraft.world.level.block.entity.BlockEntityType<?> type,BlockPos pos,BlockState state) { super(type,pos,state); }
    /** Collected goods that hoppers may take from below. */
    private boolean output() { return getBlockState().is(EGGS.get()) || getBlockState().is(GnomeMine.CART.get()); }
    /** Blocks whose contents are visible in the world. */
    private boolean shown() { return output() || getBlockState().is(FEED.get()) || getBlockState().is(GnomeMine.MINE.get()); }

    static final int DURATION = 15 * 20;
    private int elapsed = DURATION;
    private int placed;
    private boolean paid;
    private BlockPos obstruction;

    /** Every part except the controller, from the ground up. */
    static List<CoopLayout.Piece> order(Direction inward) {
        return CoopLayout.parts(inward).stream().filter(p -> !p.state().is(COOP.get()))
            .sorted(Comparator.comparingInt(CoopLayout.Piece::y).thenComparingInt(CoopLayout.Piece::z)
                .thenComparingInt(CoopLayout.Piece::x)).toList();
    }
    private List<CoopLayout.Piece> buildOrder(Direction dir) {
        return getBlockState().is(COOP.get()) ? order(dir) : HallLayout.order(HallLayout.project(getBlockState()),dir);
    }
    void begin(boolean paid) {
        this.paid=paid;
        elapsed=placed=0;
        setChanged();
    }
    boolean building() { return elapsed<DURATION; }
    Component progress() {
        return obstruction==null ? Component.translatable("plan.passatempos.progress",elapsed*100/DURATION)
            : Component.translatable("plan.passatempos.paused",obstruction.toShortString());
    }
    void advance(ServerLevel server) {
        var site=Coop.layout(this);
        var order=buildOrder(site.inward());
        int due=(elapsed+1)*order.size()/DURATION;
        while (placed<due) {
            var part=order.get(placed);
            var pos=site.at(part.x(),part.y(),part.z());
            if (!Blueprint.clear(server,pos,part.y()==0) || !server.setBlock(pos,part.state(),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE)) {
                obstruction=pos;
                return;
            }
            placed++;
            setChanged();
        }
        obstruction=null;
        elapsed++;
        setChanged();
    }
    private void refund(ServerLevel server,BlockPos pos) {
        paid=false;
        var order=buildOrder(Coop.layout(this).inward());
        var bill=new java.util.LinkedHashMap<Item,Integer>();
        for (int i=placed;i<order.size();i++) bill.merge(order.get(i).state().getBlock().asItem(),1,Integer::sum);
        bill.forEach((item,count) -> {
            int limit=item.getDefaultInstance().getMaxStackSize();
            for (int left=count;left>0;left-=limit)
                net.minecraft.world.level.block.Block.popResource(server,pos,new ItemStack(item,Math.min(left,limit)));
        });
    }
    @Override public int getContainerSize() { return 9; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items=stacks; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override protected ChestMenu createMenu(int id,Inventory inv) {
        return new ChestMenu(MenuType.GENERIC_9x1,id,inv,this,1) {
            @Override protected Slot addSlot(Slot slot) {
                if (slot.container==CoopStorage.this) return super.addSlot(new Slot(slot.container,slot.getContainerSlot(),slot.x,slot.y) {
                    @Override public boolean mayPlace(ItemStack stack) { return canPlaceItem(getContainerSlot(),stack); }
                });
                return super.addSlot(slot);
            }
            @Override public boolean canDragTo(Slot slot) {
                return slot.container!=CoopStorage.this || getBlockState().is(FEED.get());
            }
        };
    }
    @Override public boolean canPlaceItem(int i,ItemStack stack) {
        return getBlockState().is(FEED.get()) && (stack.is(ItemTags.CHICKEN_FOOD) || stack.is(Garden.FEED.get()) || Supply.grain(stack) || Passatempos.Companion.getSeeds().contains(stack.getItem()));
    }
    @Override public int[] getSlotsForFace(Direction face) {
        return (face==Direction.DOWN ? output() : getBlockState().is(FEED.get())) ? SLOTS : NONE;
    }
    @Override public boolean canPlaceItemThroughFace(int i,ItemStack stack,Direction face) {
        return face!=Direction.DOWN && canPlaceItem(i,stack);
    }
    @Override public boolean canTakeItemThroughFace(int i,ItemStack stack,Direction face) {
        return face==Direction.DOWN && output();
    }
    // Soy feed first, then grain, then the plainest seeds.
    private static int rank(ItemStack meal) {
        return meal.is(Garden.FEED.get()) ? -2 : Supply.grain(meal) ? -1 : SeedBag.quality(meal);
    }
    int seed() {
        int best=-1;
        for (int i : SLOTS) if (canPlaceItem(i,items.get(i)) && (best<0 || rank(items.get(i))<rank(items.get(best)))) best=i;
        return best;
    }
    boolean deposit(ItemStack egg) {
        for (int i : SLOTS) {
            var stack=items.get(i);
            if (ItemStack.isSameItemSameComponents(stack,egg) && stack.getCount()+egg.getCount()<=stack.getMaxStackSize()) {
                stack.grow(egg.getCount());
                setChanged();
                return true;
            }
        }
        for (int i : SLOTS) if (items.get(i).isEmpty()) {
            setItem(i,egg.copy());
            return true;
        }
        return false;
    }
    void plate(int n,String name) {
        if (number==n && label.equals(name)) return;
        number=n;
        label=name;
        setChanged();
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag=new CompoundTag();
        tag.putString("label",label);
        tag.putInt("number",number);
        if (shown()) {
            var out=TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,registries);
            ContainerHelper.saveAllItems(out,items);
            tag.merge(out.buildResult());
        }
        return tag;
    }
    @Override public void setChanged() {
        super.setChanged();
        if (level!=null && !level.isClientSide() && shown())
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        herd.clear();
        for (int slot=0;slot<8;slot++) {
            UUID animal=in.read("bed"+slot,UUIDUtil.CODEC).orElse(null);
            if (animal!=null) herd.put(slot,animal);
        }
        reach=Math.clamp(in.getIntOr("reach",0),0,Supply.MAX_LEVEL);
        dined=in.getLongOr("dined",Long.MIN_VALUE);
        supplied=in.getLongOr("supplied",Long.MIN_VALUE);
        work=Math.clamp(in.getIntOr("work",0),0,7);
        farm=in.read("farm",UUIDUtil.CODEC).orElse(null);
        label=in.getStringOr("label","");
        number=in.getIntOr("number",0);
        elapsed=Math.clamp(in.getIntOr("elapsed",DURATION),0,DURATION);
        placed=Math.max(0,in.getIntOr("placed",0));
        paid=in.getBooleanOr("paid",false);
        items=NonNullList.withSize(9,ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in,items);
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        herd.forEach((slot,id) -> out.store("bed"+slot,UUIDUtil.CODEC,id));
        if (reach>0) out.putInt("reach",reach);
        if (dined!=Long.MIN_VALUE) out.putLong("dined",dined);
        if (supplied!=Long.MIN_VALUE) out.putLong("supplied",supplied);
        if (work>0) out.putInt("work",work);
        if (farm!=null) out.store("farm",UUIDUtil.CODEC,farm);
        if (building()) {
            out.putInt("elapsed",elapsed);
            out.putInt("placed",placed);
            out.putBoolean("paid",paid);
        }
        out.putString("label",label);
        out.putInt("number",number);
        ContainerHelper.saveAllItems(out,items);
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state) {
        if (paid && building() && level instanceof ServerLevel server) refund(server,pos);
        if (reach>0 && level instanceof ServerLevel server)
            net.minecraft.world.level.block.Block.popResource(server,pos,new ItemStack(Supply.PULLEY.get(),reach));
        if (getBlockState().is(COOP.get()) && level instanceof ServerLevel server) {
            var data=Coop.registry(server);
            for (var h : data.flock(Coop.dim(server),pos)) data.release(h.hen());
        }
        super.preRemoveSideEffects(pos,state);
    }
}
