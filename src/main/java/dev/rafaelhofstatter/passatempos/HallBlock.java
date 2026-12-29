package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;

public final class HallBlock extends Rural.Facing implements EntityBlock {
    HallBlock(Properties p) { super(p.pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)); }
    static boolean controller(BlockState s) { return s.is(STABLE.get()) || s.is(BARN.get()); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return controller(state) ? new CoopStorage(pos,state) : new HallInventory(pos,state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
        if (l.isClientSide() || !controller(s) || type!=COOP_TYPE.get()) return null;
        return (level,pos,state,be) -> {
            var box=(CoopStorage)be;
            var server=(ServerLevel)level;
            if (box.building()) box.advance(server);
            else if (state.is(STABLE.get()) && Math.floorMod(level.getGameTime()+pos.asLong(),20)==0)
                StableRoutine.update(server,box);
            else if (state.is(BARN.get()) && Math.floorMod(level.getGameTime()+pos.asLong(),Supply.PERIOD)==0)
                Supply.update(server,box);
        };
    }
    static Component text(String key,Object... args) { return Component.translatable("hall.passatempos."+key,args); }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.SUCCESS;
        var server=p.level();
        if (level.getBlockEntity(pos) instanceof HallInventory inv) {
            if (!state.is(SILO.get())) p.openMenu(inv);
            else {
                var hand=p.getMainHandItem();
                if (hand.isEmpty() && !p.isShiftKeyDown()) {
                    var stack=inv.take(64);
                    if (!stack.isEmpty() && !p.getInventory().add(stack)) p.drop(stack,false);
                } else if (!hand.isEmpty()) {
                    if (!inv.canPlaceItem(0,hand)) {
                        p.sendOverlayMessage(text(inv.assembled() ? "reject" : "shell"));
                        return InteractionResult.SUCCESS;
                    }
                    inv.deposit(p.hasInfiniteMaterials() ? hand.copy() : hand);
                }
                p.sendOverlayMessage(inv.isEmpty() ? text("empty") : text("stock",inv.sample().getHoverName(),inv.total()));
            }
        } else if (level.getBlockEntity(pos) instanceof CoopStorage box) {
            if (box.building()) p.sendOverlayMessage(box.progress());
            else {
                var missing=HallLayout.missing(level,box);
                if (missing!=null) p.sendOverlayMessage(text("missing",missing.toShortString()));
                else if (state.is(STABLE.get())) p.sendOverlayMessage(text("herd",box.herd.size()));
                else if (p.getMainHandItem().is(Supply.PULLEY.get())) {
                    if (box.reach>=Supply.MAX_LEVEL) p.sendOverlayMessage(text("reach_max",Supply.range(box.reach)));
                    else {
                        box.reach++;
                        box.setChanged();
                        p.getMainHandItem().consume(1,p);
                        level.playSound(null,pos,net.minecraft.sounds.SoundEvents.CHAIN_PLACE,net.minecraft.sounds.SoundSource.BLOCKS,1,1);
                        p.sendOverlayMessage(text("reach",Supply.range(box.reach),Supply.targets(server,box).size()));
                    }
                } else {
                    int crops=0,occupied=0;
                    var site=Coop.layout(box);
                    for (var part : HallLayout.parts(Blueprint.Project.BARN,site.inward())) {
                        if (!part.state().is(SILO.get()) && !part.state().is(CRATE.get())) continue;
                        if (server.getBlockEntity(site.at(part.x(),0,part.z())) instanceof HallInventory storage) {
                            if (part.state().is(SILO.get())) crops+=storage.total();
                            else for (int i=0;i<27;i++) if (!storage.getItem(i).isEmpty()) occupied++;
                        }
                    }
                    p.sendOverlayMessage(text("barn",crops,occupied,Supply.range(box.reach),Supply.targets(server,box).size()));
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
}
