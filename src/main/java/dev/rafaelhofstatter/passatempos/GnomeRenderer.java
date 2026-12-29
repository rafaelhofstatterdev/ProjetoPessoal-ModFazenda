package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The sample on the plaque, the ore cart and the gnomes. They are scenery that follows the clock, not entities. */
record GnomeRenderer(ItemModelResolver resolver) implements BlockEntityRenderer<CoopStorage, GnomeRenderer.State> {
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(GnomeMine.TYPE.get(), ctx -> new GnomeRenderer(ctx.itemModelResolver()));
    }
    private static ItemStack part(String name) {
        var stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID, "parts/" + name));
        return stack;
    }
    static ItemStack portrait(int gnome) { return Models.GNOMES.get(Math.floorMod(gnome, Models.GNOMES.size())); }
    private static class Models {
        static final List<ItemStack> GNOMES = List.of(part("gnome_red"), part("gnome_green"), part("gnome_blue"), part("gnome_yellow"));
        static final ItemStack GEAR = part("gnome_gear"), WAGON = part("gnome_wagon");
    }
    static class Actor {
        final ItemStackRenderState body = new ItemStackRenderState(), gear = new ItemStackRenderState();
        GnomeWalk.Pose pose;
        int light;
    }
    static class State extends BlockEntityRenderState {
        final ItemStackRenderState sample = new ItemStackRenderState(), wagon = new ItemStackRenderState(), load = new ItemStackRenderState();
        final Actor[] gnomes = {new Actor(), new Actor(), new Actor(), new Actor()};
        Direction inward = Direction.NORTH;
        double cart;
        int cartLight;
        boolean mine;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public AABB getRenderBoundingBox(CoopStorage box) { return new AABB(box.getBlockPos()).inflate(5); }

    @Override public void extractRenderState(CoopStorage box, State s, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(box, s, partial, camera, overlay);
        s.mine = box.getBlockState().is(GnomeMine.MINE.get());
        for (var actor : s.gnomes) actor.pose = null;
        s.wagon.clear();
        s.load.clear();
        s.sample.clear();
        if (!s.mine) return;
        var level = box.getLevel();
        // GuideME scenes have their own level type and no running mine, so they show a sunny morning.
        boolean guide = !(level instanceof ClientLevel);
        var site = Coop.layout(box);
        s.inward = site.inward();
        var sample = guide ? new ItemStack(Items.RAW_COPPER) : box.getItem(0);
        if (!sample.isEmpty()) resolver.updateForTopItem(s.sample, sample, ItemDisplayContext.FIXED, level, null, 0);
        int gnomes = guide ? 3 : box.number;
        if (gnomes == 0) return;
        double time = guide ? 2100 : Math.floorMod(level.getOverworldClockTime(), 24000L) + partial;
        s.cart = GnomeWalk.cart(time);
        if (s.cart < 0) {
            resolver.updateForTopItem(s.wagon, Models.WAGON, ItemDisplayContext.NONE, level, null, 0);
            var load = guide ? sample : level.getBlockEntity(site.at(0, 0, GnomeMine.CART_Z)) instanceof CoopStorage cart ? first(cart) : ItemStack.EMPTY;
            if (!load.isEmpty()) resolver.updateForTopItem(s.load, load, ItemDisplayContext.GROUND, level, null, 0);
            s.cartLight = light(level, site.at(0, 0, (int) Math.round(s.cart)));
        }
        for (int i = 0; i < Math.min(gnomes, s.gnomes.length); i++) {
            var actor = s.gnomes[i];
            actor.pose = GnomeWalk.pose(i, time, spot -> guide || free(level, site, spot));
            if (actor.pose == null) continue;
            resolver.updateForTopItem(actor.body, Models.GNOMES.get(i), ItemDisplayContext.NONE, level, null, 0);
            actor.gear.clear();
            if (actor.pose.gear()) resolver.updateForTopItem(actor.gear, Models.GEAR, ItemDisplayContext.NONE, level, null, 0);
            var p = actor.pose;
            actor.light = light(level, site.at((int) Math.round(p.x()), (int) Math.floor(p.y() + .3), (int) Math.round(p.z())));
        }
    }
    private static int light(Level level, BlockPos pos) { return LevelRenderer.getLightCoords(level, pos); }
    private static ItemStack first(CoopStorage cart) {
        for (int i = 0; i < cart.getContainerSize(); i++) if (!cart.getItem(i).isEmpty()) return cart.getItem(i);
        return ItemStack.EMPTY;
    }
    private static boolean free(Level level, CoopLayout site, GnomeWalk.Spot spot) {
        var pos = site.at((int) Math.round(spot.x()), GnomeMine.height(spot.x(), spot.z()), (int) Math.round(spot.z()));
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
            && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP, net.minecraft.world.level.block.SupportType.CENTER);
    }

    /** Moves the pose from the plaque to a point of the garden. */
    private static void go(PoseStack pose, State s, double x, double y, double z) {
        var right = s.inward.getClockWise();
        pose.translate(.5 + right.getStepX() * x + s.inward.getStepX() * z, y - GnomeMine.CONTROL_Y, .5 + right.getStepZ() * x + s.inward.getStepZ() * z);
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (!s.mine) return;
        // Model fronts look north, out of the hill.
        float out = -s.inward.toYRot();
        if (!s.sample.isEmpty()) {
            pose.pushPose();
            pose.translate(.5, .47, .5);
            pose.mulPose(Axis.YP.rotationDegrees(out));
            pose.translate(0, 0, -.235);
            pose.scale(.5f, .5f, .5f);
            s.sample.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        if (!s.wagon.isEmpty()) {
            pose.pushPose();
            go(pose, s, 0, 2 / 16., s.cart);
            pose.mulPose(Axis.YP.rotationDegrees(out));
            pose.pushPose();
            pose.translate(0, .5, 0);
            s.wagon.submit(pose, nodes, s.cartLight, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
            if (!s.load.isEmpty()) for (int i = 0; i < 5; i++) {
                pose.pushPose();
                pose.translate(-.13 + .13 * (i % 3), .4 + .06 * (i % 2), -.17 + .085 * i);
                pose.mulPose(Axis.YP.rotationDegrees(i * 67));
                pose.scale(.62f, .62f, .62f);
                s.load.submit(pose, nodes, s.cartLight, OverlayTexture.NO_OVERLAY, 0);
                pose.popPose();
            }
            pose.popPose();
        }
        for (var actor : s.gnomes) {
            if (actor.pose == null) continue;
            var p = actor.pose;
            pose.pushPose();
            go(pose, s, p.x(), p.y(), p.z());
            // Turn the local heading into the direction the hill faces.
            pose.mulPose(Axis.YP.rotationDegrees(out + (float) Math.toDegrees(p.heading())));
            pose.mulPose(Axis.ZP.rotationDegrees(p.sway()));
            pose.scale(.85f, .85f, .85f);
            pose.translate(0, .5, 0);
            actor.body.submit(pose, nodes, actor.light, OverlayTexture.NO_OVERLAY, 0);
            if (!actor.gear.isEmpty()) actor.gear.submit(pose, nodes, actor.light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
}
