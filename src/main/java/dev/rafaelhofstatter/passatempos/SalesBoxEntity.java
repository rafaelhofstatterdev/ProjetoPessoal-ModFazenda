package dev.rafaelhofstatter.passatempos;

import java.util.LinkedHashMap;
import java.util.stream.IntStream;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;

public final class SalesBoxEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    static final int PAY = 27;
    private static final int[] INPUTS = IntStream.range(0, PAY).toArray();
    private static final int[] OUTPUT = IntStream.concat(IntStream.of(PAY), IntStream.range(0, PAY)).toArray();
    private NonNullList<ItemStack> items = NonNullList.withSize(PAY + 1, ItemStack.EMPTY);

    SalesBoxEntity(BlockPos pos, BlockState state) {
        super(SeedShop.BOX_TYPE.get(), pos, state);
    }

    static int price(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (Livestock.product(stack.getItem()))
            return Livestock.units(stack.getOrDefault(Passatempos.Companion.getSeedQuality().get(), SeedQuality.GRAY));
        if (stack.is(Items.CARROT) || stack.is(Items.POTATO)) return 32;
        if (stack.is(Items.PUMPKIN) || stack.is(Items.WHEAT) || stack.is(Items.BEETROOT)) return 16;
        for (var crop : Garden.CROPS) if (stack.is(crop.produce().get())) return 16;
        if (stack.is(Garden.ROASTED_COFFEE.get()) || stack.is(Garden.GROUND.get())) return 8;
        if (stack.is(Garden.BREW.get())) return 4;
        if (stack.is(Garden.ESPRESSO.get()) || stack.is(Garden.LATTE.get()) || stack.is(Garden.MOCHA.get()) || stack.is(Garden.BEER.get())) return 2;
        if (stack.is(Garden.ROASTED.get())) return 8;
        if (stack.is(Garden.SALAD.get())) return 2;
        if (!SeedShop.seeds().contains(stack.getItem())) return 0;
        return switch (SeedBag.quality(stack)) {
            case 2 -> 2;
            case 1 -> 8;
            default -> 32;
        };
    }

    private record Lot(Item item, int units) {}

    void sell() {
        var payment = items.get(PAY);
        if (!payment.isEmpty() && !payment.is(Items.EMERALD)) return;
        int space = Items.EMERALD.getDefaultInstance().getMaxStackSize() - payment.getCount();
        if (space <= 0) return;
        var counts = new LinkedHashMap<Lot, Integer>();
        for (int i : INPUTS) {
            var stack = items.get(i);
            int units = price(stack);
            if (units > 0) counts.merge(new Lot(stack.getItem(), units), stack.getCount(), Integer::sum);
        }
        int earned = 0;
        for (var entry : counts.entrySet()) {
            var lot = entry.getKey();
            int batches = Math.min(space - earned, entry.getValue() / lot.units);
            int remaining = batches * lot.units;
            for (int i : INPUTS) {
                if (remaining == 0) break;
                var stack = items.get(i);
                if (stack.is(lot.item) && price(stack) == lot.units) {
                    int sold = ContainerHelper.removeItem(items, i, remaining).getCount();
                    remaining -= sold;
                    if (lot.item == Items.MILK_BUCKET) items.set(i, new ItemStack(Items.BUCKET, sold));
                }
            }
            earned += batches;
            if (earned == space) break;
        }
        if (earned > 0) {
            items.set(PAY, new ItemStack(Items.EMERALD, payment.getCount() + earned));
            super.setChanged();
        }
    }

    // Wait until hopper transfers have committed before consuming their input.
    @Override public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    @Override public int[] getSlotsForFace(Direction face) { return face == Direction.DOWN ? OUTPUT : INPUTS; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot < PAY && price(stack) > 0; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face != Direction.DOWN && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face == Direction.DOWN && (slot == PAY || stack.is(Items.BUCKET));
    }
    @Override public int getContainerSize() { return PAY + 1; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return SeedShop.BOX.get().getName(); }
    @Override protected SalesMenu createMenu(int id, Inventory inv) { return new SalesMenu(id, inv, this); }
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
