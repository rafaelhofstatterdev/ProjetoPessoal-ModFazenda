package dev.rafaelhofstatter.passatempos;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import dev.rafaelhofstatter.passatempos.Orders.Ledger;

final class OrderBoard extends Rural.Facing {
    static final int BUY = 10;
    OrderBoard(Properties p) { super(p); }
    static Component text(String key, Object... args) { return Component.translatable("orders.passatempos." + key, args); }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return s.getValue(Greenhouse.INWARD).getStepX() == 0 ? Block.box(0,0,5,16,24,11) : Block.box(5,0,0,11,24,16);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && !p.isSpectator()) open(p, pos, Component.empty());
        return InteractionResult.SUCCESS;
    }

    private static UUID owner(ServerPlayer p) {
        var farm = FarmDesk.registry(p).current(p.getUUID());
        return farm == null ? p.getUUID() : farm.id();
    }
    static Ledger ledger(ServerPlayer p) {
        var level = p.level();
        return Orders.get(level).ledger(owner(p), level.getSeed(), Orders.week(level.getOverworldClockTime()));
    }
    static void open(ServerPlayer p, BlockPos pos, Component message) {
        var farm = FarmDesk.registry(p).current(p.getUUID());
        var view = ledger(p);
        String name = farm == null ? "" : farm.name();
        p.openMenu(new SimpleMenuProvider((id, inv, player) -> new Menu(id, inv, pos, view, name, message), SeedShop.ORDERS.get().getName()), buf -> {
            Menu.VIEW.encode(buf, view);
            buf.writeUtf(name);
            net.minecraft.network.chat.ComponentSerialization.STREAM_CODEC.encode(buf, message);
        });
    }

    static final class Menu extends AbstractContainerMenu {
        static final StreamCodec<ByteBuf, Ledger> VIEW = ByteBufCodecs.fromCodec(Ledger.CODEC);
        private final BlockPos board;
        final Ledger view;
        final String farm;
        final Component message;
        Menu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
            this(id, inv, null, VIEW.decode(buf), buf.readUtf(), net.minecraft.network.chat.ComponentSerialization.STREAM_CODEC.decode(buf));
        }
        Menu(int id, Inventory inv, BlockPos board, Ledger view, String farm, Component message) {
            super(SeedShop.ORDER_MENU.get(), id);
            this.board = board;
            this.view = view;
            this.farm = farm;
            this.message = message;
            addStandardInventorySlots(inv, 65, 161);
        }
        @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
        @Override public boolean stillValid(Player player) {
            return board == null || player.level().getBlockState(board).is(SeedShop.ORDERS.get()) && player.distanceToSqr(Vec3.atCenterOf(board)) <= 64;
        }
        @Override public boolean clickMenuButton(Player player, int button) {
            if (!(player instanceof ServerPlayer p) || board == null || !stillValid(player)) return false;
            // Farm mates may have changed the ledger, or the week may have turned, while this screen was open.
            var current = ledger(p);
            var orders = Orders.get(p.level());
            Component result;
            if (current.week() != view.week() || !current.owner().equals(view.owner())) result = text("expired");
            else if (button >= BUY) {
                int prize = button - BUY;
                if (!orders.buy(current.owner(), prize)) result = text("locked");
                else {
                    p.getInventory().placeItemBackInInventory(new ItemStack(Prize.ALL.get(prize).get()));
                    result = text("bought", Prize.ALL.get(prize).get().getName());
                    p.level().playSound(null, board, SoundEvents.VILLAGER_YES, SoundSource.BLOCKS, .7f, 1);
                }
            } else {
                if (button < 0 || button >= current.orders().size()) return false;
                var order = current.orders().get(button);
                int reward = orders.deliver(current.owner(), button, p.getInventory().getNonEquipmentItems());
                if (reward == 0) result = text(order.done() ? "closed" : "short");
                else {
                    if (order.item() == Items.MILK_BUCKET)
                        for (int i = 0; i < order.need(); i++) p.getInventory().placeItemBackInInventory(new ItemStack(Items.BUCKET));
                    p.getInventory().setChanged();
                    result = text("delivered", reward);
                    p.level().playSound(null, board, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, .6f, 1);
                }
            }
            open(p, board, result);
            return true;
        }
    }
}
