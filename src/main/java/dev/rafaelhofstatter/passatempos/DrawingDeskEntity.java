package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;

public final class DrawingDeskEntity extends BaseContainerBlockEntity {
    private NonNullList<ItemStack> items = NonNullList.withSize(DeskMenu.SIZE, ItemStack.EMPTY);

    DrawingDeskEntity(BlockPos pos, BlockState state) {
        super(SeedShop.DESK_TYPE.get(), pos, state);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return DeskMenu.accepts(stack); }
    @Override public int getContainerSize() { return DeskMenu.SIZE; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return SeedShop.DESK.get().getName(); }
    @Override protected DeskMenu createMenu(int id, Inventory inv) { return new DeskMenu(id, inv, this); }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }
}
