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
    @Override public boolean canPlaceItem(int i,ItemStack s) {
        if (getBlockState().is(CRATE.get())) return true;
        if (getBlockState().is(TROUGH.get())) return s.is(Items.WHEAT);
        var first=sample();
        return harvest(s) && (first.isEmpty() || ItemStack.isSameItemSameComponents(s,first));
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
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items=NonNullList.withSize(getContainerSize(),ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in,items);
    }
}
