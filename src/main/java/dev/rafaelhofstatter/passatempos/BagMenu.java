package dev.rafaelhofstatter.passatempos;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class BagMenu extends AbstractContainerMenu {
    private final ItemStack bag;
    private final SimpleContainer contents;
    private final int locked;
    private final DataSlot selection = DataSlot.standalone();

    BagMenu(int id, Inventory inventory, int locked) {
        super(SeedShop.BAG_MENU.get(), id);
        this.locked = locked;
        bag = inventory.getItem(locked);
        contents = SeedBag.read(bag);
        selection.set(SeedBag.selected(bag));
        addDataSlot(selection);
        for (int i = 0; i < SeedBag.SIZE; i++) {
            addSlot(new Slot(contents, i, 20 + i % 9 * 18, 29 + i / 9 * 18) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return SeedShop.seeds().contains(stack.getItem());
                }
            });
        }
        addStandardInventorySlots(inventory, 20, 127);
    }

    @Override
    protected void addInventoryHotbarSlots(net.minecraft.world.Container inv, int left, int top) {
        for (int i = 0; i < 9; i++) {
            boolean enabled = i != locked;
            addSlot(new Slot(inv, i, left + 18 * i, top) {
                @Override public boolean mayPickup(Player player) { return enabled; }
                @Override public boolean mayPlace(ItemStack stack) { return enabled; }
            });
        }
    }

    public int selected() { return selection.get(); }

    @Override
    public boolean stillValid(Player player) {
        return player.getInventory().getItem(locked) == bag && bag.is(SeedShop.BAG.get());
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.SWAP && button == locked) return;
        if (index >= SeedBag.SIZE && index < slots.size() && getSlot(index).getContainerSlot() == locked) return;
        if (!player.level().isClientSide() && !stillValid(player)) return;
        boolean choose = input == ContainerInput.PICKUP && button == 1 && getCarried().isEmpty()
            && index >= 0 && index < SeedBag.SIZE && getSlot(index).hasItem();
        int current = choose ? index : selected();
        var seed = current < 0 ? ItemStack.EMPTY : contents.getItem(current).copy();
        if (!choose) super.clicked(index, button, input, player);
        if (input == ContainerInput.QUICK_CRAFT && getQuickcraftHeader(button) != 2) return;
        int next = SeedBag.organize(contents, seed);
        if (next < 0 && current < 0 && !contents.isEmpty()) next = 0;
        selection.set(next);
        if (!player.level().isClientSide()) SeedBag.save(bag, contents, next);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var before = stack.copy();
        if (index < SeedBag.SIZE) {
            if (!moveItemStackTo(stack, SeedBag.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!SeedShop.seeds().contains(stack.getItem()) || !moveItemStackTo(stack, 0, SeedBag.SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }
}
