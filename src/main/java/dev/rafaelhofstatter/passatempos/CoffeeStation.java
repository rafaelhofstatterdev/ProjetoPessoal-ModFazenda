package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.world.level.block.state.StateDefinition;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;

public final class CoffeeStation extends Block implements EntityBlock {
    final int kind;
    static final int INPUT = 0, SUPPLY = 1, CUP = 2, EXTRA = 3, OUTPUT = 4;
    static final int[] TIMES = {100, 40, 80};

    CoffeeStation(Properties p, int kind) {
        super(p.strength(2).noOcclusion().sound(SoundType.COPPER));
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override public Work newBlockEntity(BlockPos pos, BlockState state) { return new Work(pos, state); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server && level.getBlockEntity(pos) instanceof Work work)
            server.openMenu(work, buf -> buf.writeVarInt(kind));
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Work work && work.remaining > 0) {
            work.advance();
            if (work.remaining == 0) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
            if (work.remaining > 0) level.scheduleTick(pos, this, 1);
        }
    }

    static boolean accepts(int kind, int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT -> stack.is(kind == 0 ? Garden.CROPS.get(13).produce().get() :
                kind == 1 ? Garden.ROASTED_COFFEE.get() : Garden.GROUND.get());
            case SUPPLY -> kind == 0 ? stack.is(Items.COAL) || stack.is(Items.CHARCOAL)
                : kind == 2 && stack.is(Items.WATER_BUCKET);
            case CUP -> kind == 2 && stack.is(Garden.CUP.get());
            case EXTRA -> kind == 2 && (stack.is(Items.MILK_BUCKET) || stack.is(Items.COCOA_BEANS));
            default -> false;
        };
    }

    static final class Work extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
        final int kind;
        int remaining, charge, choice;

        Work(BlockPos pos, BlockState state) {
            super(SeedShop.COFFEE_TYPE.get(), pos, state);
            kind = ((CoffeeStation) state.getBlock()).kind;
        }

        private Item result(int recipe) {
            if (kind == 0) return Garden.ROASTED_COFFEE.get();
            if (kind == 1) return Garden.GROUND.get();
            return switch (recipe) {
                case 1 -> Garden.ESPRESSO.get();
                case 2 -> Garden.LATTE.get();
                case 3 -> Garden.MOCHA.get();
                default -> Garden.BREW.get();
            };
        }

        private boolean ready(int recipe) {
            var out = getItem(OUTPUT);
            if (!out.isEmpty() && (!out.is(result(recipe)) || out.getCount() >= out.getMaxStackSize())) return false;
            if (!accepts(kind, INPUT, getItem(INPUT)) || getItem(INPUT).getCount() < (recipe == 1 ? 2 : 1)) return false;
            if (kind != 1 && charge == 0 && !accepts(kind, SUPPLY, getItem(SUPPLY))) return false;
            return kind != 2 || getItem(CUP).is(Garden.CUP.get())
                && (recipe != 2 || getItem(EXTRA).is(Items.MILK_BUCKET))
                && (recipe != 3 || getItem(EXTRA).is(Items.COCOA_BEANS));
        }

        boolean start(int recipe) {
            if (remaining != 0 || recipe < 0 || recipe > (kind == 2 ? 3 : 0) || !ready(recipe)) return false;
            choice = recipe;
            remaining = TIMES[kind];
            setChanged();
            if (level != null) {
                level.setBlock(worldPosition, getBlockState().setValue(LIT, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            }
            return true;
        }

        // Commit only when the complete batch still fits, even after a hopper or player moves items.
        void advance() {
            if (remaining <= 0) return;
            if (!ready(choice)) remaining = 0;
            else if (--remaining == 0) {
                removeItem(INPUT, choice == 1 ? 2 : 1);
                if (kind == 0 && charge == 0) {
                    removeItem(SUPPLY, 1);
                    charge = 8;
                }
                if (kind == 2) {
                    if (charge == 0) {
                        setItem(SUPPLY, new ItemStack(Items.BUCKET));
                        charge = 4;
                    }
                    removeItem(CUP, 1);
                    if (choice == 2) setItem(EXTRA, new ItemStack(Items.BUCKET));
                    if (choice == 3) removeItem(EXTRA, 1);
                }
                if (kind != 1) charge--;
                setItem(OUTPUT, new ItemStack(result(choice), getItem(OUTPUT).getCount()+1));
            }
            setChanged();
        }

        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return accepts(kind, slot, stack); }
        @Override public int getContainerSize() { return 5; }
        @Override protected NonNullList<ItemStack> getItems() { return items; }
        @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
        @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
        @Override protected CoffeeMenu createMenu(int id, Inventory inv) { return new CoffeeMenu(id, inv, this, kind); }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            ContainerHelper.loadAllItems(input, items);
            remaining = input.getIntOr("remaining", 0);
            charge = input.getIntOr("charge", 0);
            choice = input.getIntOr("choice", 0);
        }
        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, items);
            output.putInt("remaining", remaining);
            output.putInt("charge", charge);
            output.putInt("choice", choice);
        }
    }
}
