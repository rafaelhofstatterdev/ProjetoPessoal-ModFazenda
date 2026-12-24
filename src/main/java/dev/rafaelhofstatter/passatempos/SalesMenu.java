package dev.rafaelhofstatter.passatempos;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

final class SalesMenu extends AbstractContainerMenu {
    private final Container box;

    SalesMenu(int id, Inventory inv, Container box) {
        super(SeedShop.SALES_MENU.get(), id);
        this.box = box;
        for (int i = 0; i < SalesBoxEntity.PAY; i++) {
            addSlot(new Slot(box, i, 10 + i % 9 * 18, 30 + i / 9 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return SalesBoxEntity.price(stack) > 0; }
            });
        }
        addSlot(new Slot(box, SalesBoxEntity.PAY, 206, 51) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addStandardInventorySlots(inv, 50, 139);
    }

    @Override public boolean stillValid(Player player) { return box.stillValid(player); }

    @Override public void clicked(int index, int button, ContainerInput input, Player player) {
        super.clicked(index, button, input, player);
        if (box instanceof SalesBoxEntity entity) entity.sell();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var original = stack.copy();
        int start = box.getContainerSize();
        if (index < start) {
            if (!moveItemStackTo(stack, start, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, SalesBoxEntity.PAY, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
