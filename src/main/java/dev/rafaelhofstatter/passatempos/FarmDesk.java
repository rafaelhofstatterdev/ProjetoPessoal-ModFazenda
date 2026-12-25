package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import dev.rafaelhofstatter.passatempos.FarmRegistry.*;

public final class FarmDesk extends Rural.Facing {
    FarmDesk(Properties p) { super(p); }
    static Component text(String key, Object... args) {
        return Component.translatable("farm.passatempos."+key,args);
    }
    static FarmRegistry registry(ServerPlayer player) {
        return player.level().getServer().overworld().getDataStorage().computeIfAbsent(FarmRegistry.TYPE);
    }
    static Person person(ServerPlayer p) { return new Person(p.getUUID(),p.getGameProfile().name()); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) open(server,pos,"");
        return InteractionResult.SUCCESS;
    }

    static void open(ServerPlayer p, BlockPos pos, String message) {
        var data = registry(p);
        var farm = data.current(p.getUUID());
        boolean owner = farm != null && farm.owns(p.getUUID());
        // Invited players only see the identity and founder, never the roster.
        List<Farm> view = farm == null ? data.invitations(p.getUUID()).stream()
            .map(f -> f.roster(List.of(),List.of())).toList()
            : List.of(owner ? farm : farm.roster(farm.members(),List.of()));
        p.openMenu(new SimpleMenuProvider((id,inv,player) -> new Menu(id,pos,view,farm!=null,owner,message),
            SeedShop.ADMIN.get().getName()), buf -> {
                buf.writeBoolean(farm!=null);
                buf.writeBoolean(owner);
                buf.writeUtf(message);
                Menu.VIEW.encode(buf,view);
            });
    }

    static final class Menu extends AbstractContainerMenu {
        static final StreamCodec<io.netty.buffer.ByteBuf,List<Farm>> VIEW = ByteBufCodecs.fromCodec(Farm.CODEC.listOf().fieldOf("view").codec());
        final BlockPos desk;
        final List<Farm> view;
        final boolean joined, owner;
        final String message;
        Menu(int id, RegistryFriendlyByteBuf buf) {
            super(SeedShop.ADMIN_MENU.get(),id);
            desk=null;
            joined=buf.readBoolean();
            owner=buf.readBoolean();
            message=buf.readUtf();
            view=VIEW.decode(buf);
        }
        Menu(int id, BlockPos desk, List<Farm> view, boolean joined, boolean owner, String message) {
            super(SeedShop.ADMIN_MENU.get(),id);
            this.desk=desk;
            this.view=view;
            this.joined=joined;
            this.owner=owner;
            this.message=message;
        }
        @Override public ItemStack quickMoveStack(Player player,int slot) { return ItemStack.EMPTY; }
        @Override public boolean stillValid(Player player) {
            return desk==null || player.level().getBlockState(desk).is(SeedShop.ADMIN.get()) && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(desk)) <= 64;
        }
    }

    record Request(int menu, Action action, int row, String value, int crest) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID,"manage_farm"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC = StreamCodec.of((buf,r) -> {
            buf.writeVarInt(r.menu);
            buf.writeEnum(r.action);
            buf.writeVarInt(r.row);
            buf.writeUtf(r.value,24);
            buf.writeVarInt(r.crest);
        },buf -> new Request(buf.readVarInt(),buf.readEnum(Action.class),buf.readVarInt(),buf.readUtf(24),buf.readVarInt()));
        @Override public Type<Request> type() { return TYPE; }

        void handle(ServerPlayer p) {
            if (!(p.containerMenu instanceof Menu m) || m.containerId!=menu || !m.stillValid(p)) return;
            Farm farm=m.joined ? m.view.getFirst() : null;
            Person target=null;
            ServerPlayer online=null;
            if (action==Action.ACCEPT || action==Action.DECLINE) {
                if (m.joined || row<0 || row>=m.view.size()) return;
                farm=m.view.get(row);
            } else if (action==Action.INVITE) {
                if (!m.owner) return;
                online=p.level().getServer().getPlayerList().getPlayerByName(value.strip());
                if (online!=null) target=person(online);
            } else if (action==Action.REMOVE || action==Action.TRANSFER || action==Action.REVOKE) {
                if (!m.owner || farm==null) return;
                var list=action==Action.REVOKE ? farm.invited() : farm.members();
                if (row<0 || row>=list.size()) return;
                target=list.get(row);
            }
            String error=registry(p).apply(person(p),action,farm==null ? null : farm.id(),target,value,crest);
            if (error.isEmpty() && online!=null && farm!=null)
                online.sendSystemMessage(text("invitation",p.getName(),farm.name()));
            open(p,m.desk,error.isEmpty() && action!=Action.REFRESH ? "ok" : error);
        }
    }
    static void network(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Request.TYPE, Request.CODEC, (r, ctx) -> {
            if (ctx.player() instanceof ServerPlayer p) r.handle(p);
        });
    }
}
