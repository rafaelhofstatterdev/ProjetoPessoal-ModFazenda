package dev.rafaelhofstatter.passatempos;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.network.chat.Component;
import java.util.Map;
import java.util.List;

final class DeskMenu extends AbstractContainerMenu {
    private final Container box;
    private final DataSlot coop = DataSlot.standalone();

    DeskMenu(int id, Inventory inv, Container box) {
        super(SeedShop.DESK_MENU.get(), id);
        this.box = box;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(box, i, 188 + i % 6 * 18, 147 + i / 6 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return accepts(stack); }
            });
        }
        addStandardInventorySlots(inv, 13, 147);
        addDataSlot(coop);
    }

    boolean coop() { return coop.get() == 1; }

    static final int SIZE = 12;
    static boolean accepts(ItemStack stack) {
        return stack.is(Greenhouse.BEAM.get().asItem()) || stack.is(Greenhouse.PANEL.get().asItem())
            || stack.is(Greenhouse.DOOR.get().asItem()) || stack.is(Greenhouse.GABLED.get().asItem())
            || CoopLayout.bill().containsKey(stack.getItem());
    }

    int stored(Item item) { return box.countItem(item); }

    @Override public boolean stillValid(Player player) { return box.stillValid(player); }

    // Simulate all changes on copies so a full inventory cannot split the transaction.
    static String assemble(List<ItemStack> inventory, Container storage) {
        return assemble(inventory, storage, false);
    }

    static String assemble(List<ItemStack> inventory, Container storage, boolean coop) {
        var bill = Blueprint.required(coop);
        for (var e : bill.entrySet()) if (storage.countItem(e.getKey()) < e.getValue()) return "parts";
        var cost = Map.of(Items.PAPER, 4, Items.INK_SAC, 1);
        for (var e : cost.entrySet()) if (Blueprint.available(inventory, e.getKey()) < e.getValue()) return "cost";
        var result = new SimpleContainer(inventory.size());
        for (int i = 0; i < inventory.size(); i++) result.setItem(i, inventory.get(i).copy());
        Blueprint.take(result.getItems(), cost);
        if (!result.addItem(new ItemStack(coop ? SeedShop.COOP_PLAN.get() : Greenhouse.PLAN.get())).isEmpty()) return "space";
        var remaining = new SimpleContainer(storage.getContainerSize());
        for (int i = 0; i < storage.getContainerSize(); i++) {
            var stack = storage.getItem(i).copy();
            int n = Math.min(stack.getCount(), bill.getOrDefault(stack.getItem(), 0));
            if (n > 0) {
                bill.merge(stack.getItem(), -n, Integer::sum);
                if (!result.addItem(stack.split(n)).isEmpty()) return "space";
            }
            remaining.setItem(i, stack);
        }
        for (int i = 0; i < inventory.size(); i++) inventory.set(i, result.getItem(i));
        for (int i = 0; i < storage.getContainerSize(); i++) storage.setItem(i, remaining.getItem(i));
        storage.setChanged();
        return "done";
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > 1 || player.level().isClientSide() || player.isSpectator() || !stillValid(player)) return false;
        if (id == 1) {
            coop.set(1 - coop.get());
            broadcastChanges();
            return true;
        }
        String status = assemble(player.getInventory().getNonEquipmentItems(), box, coop());
        player.sendOverlayMessage(Component.translatable("desk.passatempos." + status));
        player.getInventory().setChanged();
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var original = stack.copy();
        int start = box.getContainerSize();
        if (index < start) {
            if (!moveItemStackTo(stack, start, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, SIZE, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
