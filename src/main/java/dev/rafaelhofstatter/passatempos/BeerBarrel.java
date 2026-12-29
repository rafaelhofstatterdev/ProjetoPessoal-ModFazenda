package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Each portion takes one hop cone, one wheat and one bottle. A sealed batch is ready after one world day. */
final class BeerBarrel extends Rural.Facing implements EntityBlock {
    static final int OPEN = 0, SEALED = 1, READY = 2;
    static final IntegerProperty STAGE = IntegerProperty.create("stage", OPEN, READY);
    static final long DAY = 24000;

    BeerBarrel(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(STAGE, OPEN));
    }
    static Component text(String key, Object... args) { return Component.translatable("brew.passatempos." + key, args); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(STAGE);
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return Block.box(1, 0, 1, 15, 15, 15);
    }
    @Override public Brew newBlockEntity(BlockPos pos, BlockState state) { return new Brew(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != Rural.BREW_TYPE.get()) return null;
        return (l, pos, s, be) -> {
            if (Math.floorMod(l.getGameTime() + pos.asLong(), 20) == 0) ((Brew) be).advance(l.getOverworldClockTime());
        };
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        int slot = Brew.slot(stack);
        if (slot < 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Brew brew) {
            if (brew.stage() != OPEN) player.sendOverlayMessage(brew.status(level.getOverworldClockTime()));
            else {
                int added = brew.add(slot, stack);
                if (added > 0) {
                    stack.consume(added, player);
                    level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, .8f, 1);
                }
                player.sendOverlayMessage(brew.status(0));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Brew brew) {
            long now = level.getOverworldClockTime();
            brew.advance(now);
            if (brew.stage() == READY || brew.stage() == OPEN && player.isShiftKeyDown()) {
                for (int i = 0; i < Brew.SIZE; i++) {
                    if (brew.stage() == READY && i != Brew.BEER) continue;
                    var item = brew.removeItemNoUpdate(i);
                    if (!item.isEmpty()) player.getInventory().placeItemBackInInventory(item);
                }
                brew.setChanged();
                brew.advance(now);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, .8f, 1);
            } else if (brew.stage() == OPEN && brew.portions() > 0) {
                brew.seal(now);
                level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, .8f, .9f);
                player.sendOverlayMessage(text("sealed", brew.portions()));
            } else player.sendOverlayMessage(brew.status(now));
        }
        return InteractionResult.SUCCESS;
    }

    static final class Brew extends BaseContainerBlockEntity implements WorldlyContainer {
        static final int HOPS = 0, WHEAT = 1, BOTTLE = 2, BEER = 3, SIZE = 4, LIMIT = 4;
        private static final int[] INPUTS = {HOPS, WHEAT, BOTTLE}, OUTPUT = {BEER};
        private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        private int stage;
        private long start;

        Brew(BlockPos pos, BlockState state) {
            super(Rural.BREW_TYPE.get(), pos, state);
            stage = state.getValue(STAGE);
        }
        int stage() { return stage; }
        static int slot(ItemStack stack) {
            if (stack.is(Garden.variety("hops").produce().get())) return HOPS;
            if (stack.is(Items.WHEAT)) return WHEAT;
            return stack.is(Items.GLASS_BOTTLE) ? BOTTLE : -1;
        }
        int portions() {
            return Math.min(getItem(HOPS).getCount(), Math.min(getItem(WHEAT).getCount(), getItem(BOTTLE).getCount()));
        }
        int add(int slot, ItemStack source) {
            int amount = Math.min(LIMIT - getItem(slot).getCount(), source.getCount());
            if (stage != OPEN || amount <= 0) return 0;
            setItem(slot, source.copyWithCount(getItem(slot).getCount() + amount));
            return amount;
        }
        private void become(int next) {
            stage = next;
            setChanged();
            if (level != null) level.setBlock(worldPosition, getBlockState().setValue(STAGE, next), Block.UPDATE_ALL);
        }
        void seal(long now) {
            start = now;
            become(SEALED);
        }
        // The overworld clock includes nights skipped in bed and time spent unloaded.
        void advance(long now) {
            if (stage == OPEN && portions() == LIMIT) seal(now);
            else if (stage == SEALED) {
                if (now < start) {
                    start = now;
                    setChanged();
                } else if (now - start >= DAY) {
                    int batch = portions();
                    for (int slot : INPUTS) getItem(slot).shrink(batch);
                    setItem(BEER, new ItemStack(Garden.BEER.get(), batch));
                    become(READY);
                }
            } else if (stage == READY && getItem(BEER).isEmpty()) become(OPEN);
        }
        Component status(long now) {
            if (stage == READY) return text("ready", getItem(BEER).getCount());
            if (stage == SEALED) {
                long left = Math.clamp(DAY - (now - start), 0, DAY);
                return text("wait", (DAY - left) * 100 / DAY, (left + 999) / 1000);
            }
            return text("fill", getItem(HOPS).getCount(), getItem(WHEAT).getCount(), getItem(BOTTLE).getCount());
        }

        @Override public int getMaxStackSize() { return LIMIT; }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) {
            return stage == OPEN && slot == slot(stack) && getItem(slot).getCount() < LIMIT;
        }
        @Override public int[] getSlotsForFace(Direction face) { return face == Direction.DOWN ? OUTPUT : INPUTS; }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
            return face != Direction.DOWN && canPlaceItem(slot, stack);
        }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
            return face == Direction.DOWN && slot == BEER;
        }
        @Override public int getContainerSize() { return SIZE; }
        @Override protected NonNullList<ItemStack> getItems() { return items; }
        @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
        @Override protected Component getDefaultName() { return Rural.BREWERY.get().getName(); }
        // The barrel is operated by hand or hopper and has no screen.
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return null; }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(in, items);
            stage = Math.clamp(in.getIntOr("stage", OPEN), OPEN, READY);
            start = in.getLongOr("start", 0);
        }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            ContainerHelper.saveAllItems(out, items);
            out.putInt("stage", stage);
            out.putLong("start", start);
        }
    }
}
