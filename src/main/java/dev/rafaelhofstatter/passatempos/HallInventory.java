package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;

final class HallInventory extends BaseContainerBlockEntity {
    private NonNullList<ItemStack> items;
    long supplied = Long.MIN_VALUE; // Last day a barn filled this trough.
    HallInventory(BlockPos pos,BlockState state) {
        super(HALL_INVENTORY.get(),pos,state);
        items=NonNullList.withSize(state.is(SILO.get()) ? 64 : 27, ItemStack.EMPTY);
    }
    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items=stacks; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override protected ChestMenu createMenu(int id,Inventory inv) {
        if (getBlockState().is(SILO.get())) return null;
        return new ChestMenu(MenuType.GENERIC_9x3,id,inv,this,3) {
            @Override protected Slot addSlot(Slot slot) {
                if (slot.container!=HallInventory.this) return super.addSlot(slot);
                return super.addSlot(new Slot(slot.container,slot.getContainerSlot(),slot.x,slot.y) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return HallInventory.this.canPlaceItem(getContainerSlot(),stack);
                    }
                });
            }
        };
    }
    static boolean harvest(ItemStack s) {
        return s.getMaxStackSize()==64 && (s.is(Items.WHEAT) || s.is(Items.CARROT) || s.is(Items.POTATO)
            || s.is(Items.BEETROOT) || s.is(Items.PUMPKIN) || Garden.CROPS.stream().anyMatch(c -> s.is(c.produce().get())));
    }
    // The port owns the inventory. A damaged shell never prevents recovery of its contents.
    boolean assembled() {
        if (level==null) return true;
        var center=worldPosition.relative(getBlockState().getValue(Greenhouse.INWARD).getOpposite());
        var inlet=worldPosition.above();
        for (var pos : BlockPos.betweenClosed(center.offset(-1,0,-1),center.offset(1,6,1))) {
            if (pos.equals(worldPosition) || pos.equals(inlet)) continue;
            if (!level.hasChunkAt(pos)) return false;
            var state=level.getBlockState(pos);
            if (!state.is(Greenhouse.BEAM.get())) return false;
            switch (state.getValue(AlpineBeam.FORM)) {
                case SILO_WALL, SILO_CAP, ROUND_LEFT, ROUND_RIGHT, CAP_LEFT, CAP_RIGHT -> {}
                default -> { return false; }
            }
        }
        return true;
    }
    @Override public boolean canPlaceItem(int i,ItemStack s) {
        if (getBlockState().is(CRATE.get())) return true;
        if (getBlockState().is(TROUGH.get())) return s.is(Items.WHEAT) || s.is(Garden.FEED.get());
        var first=sample();
        return harvest(s) && (first.isEmpty() || ItemStack.isSameItemSameComponents(s,first)) && assembled();
    }
    ItemStack sample() {
        for (var s:items) if (!s.isEmpty()) return s;
        return ItemStack.EMPTY;
    }
    int total() { return items.stream().mapToInt(ItemStack::getCount).sum(); }
    int deposit(ItemStack source) {
        if (!canPlaceItem(0,source)) return 0;
        int before=source.getCount();
        for (int i=0;i<items.size() && !source.isEmpty();i++) {
            var slot=items.get(i);
            if (slot.isEmpty()) setItem(i,source.split(Math.min(64,source.getCount())));
            else if (ItemStack.isSameItemSameComponents(slot,source)) {
                int amount=Math.min(64-slot.getCount(),source.getCount());
                slot.grow(amount);
                source.shrink(amount);
            }
        }
        setChanged();
        return before-source.getCount();
    }
    ItemStack take(int quantity) {
        for (int i=0;i<items.size();i++) if (!items.get(i).isEmpty()) return removeItem(i,quantity);
        return ItemStack.EMPTY;
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out,items);
        if (supplied!=Long.MIN_VALUE) out.putLong("supplied",supplied);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items=NonNullList.withSize(getContainerSize(),ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in,items);
        supplied=in.getLongOr("supplied",Long.MIN_VALUE);
    }
}
