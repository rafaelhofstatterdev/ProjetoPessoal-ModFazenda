package dev.rafaelhofstatter.passatempos;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class StallMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;

    StallMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(SeedShop.STALL_MENU.get(), id);
        this.access = access;
        addStandardInventorySlots(inventory, 32, 123);
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, SeedShop.STALL.get());
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean clickMenuButton(Player player, int offer) {
        if (player.level().isClientSide() || !stillValid(player) || player.isSpectator()
                || offer < 0 || offer >= SeedShop.seeds().size()) return false;
        var inv = player.getInventory();
        var seed = new ItemStack(SeedShop.seeds().get(offer));
        int pay = -1;
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(Items.EMERALD)) {
                pay = i;
                if (inv.getItem(i).getCount() == 1) break;
            }
        }
        if (pay == -1) {
            player.sendOverlayMessage(Component.translatable("passatempos.stall.no_emerald"));
            return false;
        }
        // A single emerald frees its own slot, even with a full inventory.
        int target = inv.getSlotWithRemainingSpace(seed);
        if (target < 0) target = inv.getFreeSlot();
        if (target < 0 && inv.getItem(pay).getCount() == 1) target = pay;
        if (target < 0) {
            player.sendOverlayMessage(Component.translatable("passatempos.stall.full"));
            return false;
        }
        inv.removeItem(pay, 1);
        if (inv.getItem(target).isEmpty()) inv.setItem(target, seed);
        else inv.getItem(target).grow(1);
        inv.setChanged();
        broadcastChanges();
        return true;
    }
}
