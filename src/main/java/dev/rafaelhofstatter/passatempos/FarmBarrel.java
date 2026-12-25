package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;

final class FarmBarrel extends Rural.Facing implements EntityBlock {
    FarmBarrel(Properties p) { super(p); }
    @Override public Storage newBlockEntity(BlockPos pos, BlockState state) { return new Storage(pos, state); }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Storage storage) player.openMenu(storage);
        return InteractionResult.SUCCESS;
    }

    static final class Storage extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        Storage(BlockPos pos, BlockState state) { super(Rural.BARREL_TYPE.get(), pos, state); }
        @Override public int getContainerSize() { return 27; }
        @Override protected NonNullList<ItemStack> getItems() { return items; }
        @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
        @Override protected Component getDefaultName() { return Rural.BARREL.get().getName(); }
        @Override protected ChestMenu createMenu(int id, Inventory inv) { return ChestMenu.threeRows(id, inv, this); }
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
}
