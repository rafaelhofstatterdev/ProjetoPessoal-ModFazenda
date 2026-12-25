package dev.rafaelhofstatter.passatempos;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

final class CoffeeMenu extends AbstractContainerMenu {
    final int kind, slotsCount;
    private final Container station;
    final DataSlot remaining = DataSlot.standalone(), charge = DataSlot.standalone();

    CoffeeMenu(int id, Inventory inv, Container station, int kind) {
        super(SeedShop.COFFEE_MENU.get(), id);
        this.kind = kind;
        this.station = station;
        slotsCount = kind == 2 ? 5 : kind == 1 ? 2 : 3;
        for (int i = 0; i < slotsCount; i++) {
            int index = i == slotsCount-1 ? CoffeeStation.OUTPUT : i;
            addSlot(new Slot(station, index, 24 + i*208/(slotsCount-1), 44) {
                @Override public boolean mayPlace(ItemStack stack) { return CoffeeStation.accepts(kind, index, stack); }
            });
        }
        addDataSlot(remaining);
        addDataSlot(charge);
        addStandardInventorySlots(inv, 55, 136);
    }

    @Override public void broadcastChanges() {
        if (station instanceof CoffeeStation.Work work) {
            remaining.set(work.remaining);
            charge.set(work.charge);
        }
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player player, int recipe) {
        return !player.isSpectator() && stillValid(player) && station instanceof CoffeeStation.Work work && work.start(recipe);
    }

    @Override public boolean stillValid(Player player) { return station.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var original = stack.copy();
        if (index < slotsCount) {
            if (!moveItemStackTo(stack, slotsCount, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, slotsCount-1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
