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
    private final DataSlot selected = DataSlot.standalone();

    DeskMenu(int id, Inventory inv, Container box) {
        super(SeedShop.DESK_MENU.get(), id);
        this.box = box;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(box, i, 188 + i % 10 * 18, 147 + i / 10 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return accepts(stack); }
            });
        }
        addStandardInventorySlots(inv, 13, 147);
        addDataSlot(selected);
    }

    Blueprint.Project project() { return Blueprint.Project.values()[selected.get()]; }

    static final int SIZE = 20;
    static boolean accepts(ItemStack stack) {
        return stack.is(Greenhouse.BEAM.get().asItem()) || stack.is(Greenhouse.PANEL.get().asItem())
            || stack.is(Greenhouse.DOOR.get().asItem()) || stack.is(Greenhouse.GABLED.get().asItem())
            || CoopLayout.bill().containsKey(stack.getItem())
            || stack.is(SeedShop.STABLE.get().asItem()) || stack.is(SeedShop.BARN.get().asItem())
            || stack.is(SeedShop.BED.get().asItem()) || stack.is(SeedShop.TROUGH.get().asItem()) || stack.is(SeedShop.SILO.get().asItem())
            || stack.is(SeedShop.CRATE.get().asItem()) || GnomeMine.ALL.stream().anyMatch(b -> stack.is(b.asItem()))
            || stack.is(Items.OAK_FENCE) || stack.is(Items.OAK_FENCE_GATE);
    }

    int stored(Item item) { return box.countItem(item); }

    @Override public boolean stillValid(Player player) { return box.stillValid(player); }

    // Simulate all changes on copies so a full inventory cannot split the transaction.
    static String assemble(List<ItemStack> inventory, Container storage) {
        return assemble(inventory, storage, false);
    }

    static String assemble(List<ItemStack> inventory, Container storage, boolean coop) {
        return assemble(inventory,storage,coop ? Blueprint.Project.COOP : Blueprint.Project.GREENHOUSE);
    }

    static String assemble(List<ItemStack> inventory, Container storage, Blueprint.Project project) {
        var bill = Blueprint.required(project);
        for (var e : bill.entrySet()) if (storage.countItem(e.getKey()) < e.getValue()) return "parts";
        var cost = Map.of(Items.PAPER, 4, Items.INK_SAC, 1);
        for (var e : cost.entrySet()) if (Blueprint.available(inventory, e.getKey()) < e.getValue()) return "cost";
        var result = new SimpleContainer(inventory.size());
        for (int i = 0; i < inventory.size(); i++) result.setItem(i, inventory.get(i).copy());
        Blueprint.take(result.getItems(), cost);
        if (!result.addItem(new ItemStack(project.item())).isEmpty()) return "space";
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
            selected.set((selected.get()+1) % Blueprint.Project.values().length);
            broadcastChanges();
            return true;
        }
        String status = assemble(player.getInventory().getNonEquipmentItems(), box, project());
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
