package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;

public final class Coop extends Rural.Facing implements EntityBlock {
    Coop(Properties p) { super(p.pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)); }
    static String dim(Level l) { return l.dimension().identifier().toString(); }
    static FarmRegistry registry(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(FarmRegistry.TYPE);
    }
    static Component text(String key,Object... args) { return Component.translatable("coop.passatempos."+key,args); }
    static Component name(int number,String custom) {
        return custom.isEmpty()?text("hen",number):Component.literal(custom);
    }
    static String custom(Chicken hen) { return hen.hasCustomName()?hen.getCustomName().getString():""; }
    @Override public CoopStorage newBlockEntity(BlockPos pos,BlockState state) { return new CoopStorage(pos,state); }
    @Override protected VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,BlockPos pos,CollisionContext c) {
        return s.is(COOP.get()) ? Shapes.block() : Block.box(0,0,0,16,s.is(NEST.get()) || s.is(BED.get()) ? 5 : 10,16);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
        if (l.isClientSide() || !s.is(COOP.get()) || type!=COOP_TYPE.get()) return null;
        return (level,pos,state,be) -> {
            var box=(CoopStorage)be;
            if (box.building()) box.advance((ServerLevel)level);
            else if (Math.floorMod(level.getGameTime()+pos.asLong(),20)==0) update((ServerLevel)level,box);
        };
    }
    /** Sneaking with a lead or other item in hand would otherwise skip the nest. */
    static void sneakOnNest(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        var state=e.getLevel().getBlockState(e.getPos());
        if (e.getEntity().isShiftKeyDown() && (state.is(NEST.get()) || state.is(BED.get()))) {
            e.setUseBlock(net.minecraft.util.TriState.TRUE);
            e.setUseItem(net.minecraft.util.TriState.FALSE);
        }
    }
    static void network(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(CoopMenu.Request.TYPE,CoopMenu.Request.CODEC,(r,ctx) -> {
            if (ctx.player() instanceof ServerPlayer p) r.handle(p);
        });
    }
    static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof Chicken hen && hen.level() instanceof ServerLevel l) registry(l).release(hen.getUUID());
    }
    static CoopStorage control(ServerLevel l,BlockPos pos) {
        return l.hasChunkAt(pos) && l.getBlockEntity(pos) instanceof CoopStorage c && c.getBlockState().is(COOP.get()) ? c : null;
    }
    static CoopLayout layout(CoopStorage c) { return CoopLayout.from(c.getBlockPos(),c.getBlockState()); }
    static boolean collect(Entity source,ItemStack egg) {
        if (!(source instanceof Chicken hen) || !(hen.level() instanceof ServerLevel l) ||
            !(egg.is(Items.EGG)||egg.is(Items.BLUE_EGG)||egg.is(Items.BROWN_EGG))) return false;
        var h=registry(l).home(hen.getUUID());
        if (h==null || !h.dimension().equals(dim(l))) return false;
        var c=control(l,h.controller());
        if (c==null || !h.farm().equals(c.farm)) return false;
        var site=layout(c);
        return site.interior().contains(hen.position()) && site.missing(l)==null &&
            l.getBlockEntity(site.basket()) instanceof CoopStorage bin && bin.deposit(egg);
    }
    static void update(ServerLevel l,CoopStorage c) {
        var data=registry(l);
        if (c.farm!=null && !data.exists(c.farm)) { c.farm=null; c.setChanged(); }
        var site=layout(c);
        var homes=data.flock(dim(l),c.getBlockPos());
        for (int i=0;i<6;i++) {
            var pos=site.nest(i);
            if (!l.hasChunkAt(pos) || !(l.getBlockEntity(pos) instanceof CoopStorage nest) || !nest.getBlockState().is(NEST.get())) continue;
            FarmRegistry.Roost home=null;
            for (var h:homes) if (h.slot()==i) home=h;
            if (home==null) nest.plate(0,"");
            else if (l.getEntity(home.hen()) instanceof Chicken hen) nest.plate(i+1,custom(hen));
        }
    }
    static Chicken led(ServerPlayer p,CoopLayout site) {
        var hens=p.level().getEntitiesOfClass(Chicken.class,site.interior(),h ->
            h.isAlive() && h.getLeashHolder()==p && site.interior().contains(h.position()));
        return hens.size()==1 ? hens.getFirst() : null;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p) || player.isSpectator()) return InteractionResult.SUCCESS;
        var l=p.level();
        if (!(level.getBlockEntity(pos) instanceof CoopStorage box)) return InteractionResult.FAIL;
        if (state.is(FEED.get()) || state.is(EGGS.get())) p.openMenu(box);
        else if (state.is(BED.get())) StableRoutine.select(p,pos);
        else if (state.is(COOP.get())) {
            if (box.building()) p.sendOverlayMessage(box.progress());
            else CoopMenu.open(p,box,-1,null);
        }
        else if (p.isShiftKeyDown()) {
            for (var dir:Direction.Plane.HORIZONTAL) for (int i=0;i<6;i++) {
                var delta=new CoopLayout(BlockPos.ZERO,dir).nest(i);
                var site=new CoopLayout(pos.subtract(delta),dir);
                var c=control(l,site.control());
                if (c==null || !layout(c).equals(site) || site.missing(l)!=null) continue;
                CoopMenu.open(p,c,i,led(p,site));
                return InteractionResult.SUCCESS;
            }
            p.sendOverlayMessage(text("structure"));
        } else p.sendOverlayMessage(text("hint"));
        return InteractionResult.SUCCESS;
    }
}
