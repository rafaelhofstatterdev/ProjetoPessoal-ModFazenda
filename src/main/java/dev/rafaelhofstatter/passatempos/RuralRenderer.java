package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.world.level.block.Blocks;
import static dev.rafaelhofstatter.passatempos.CoffeeRenderer.box;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public record RuralRenderer(ItemModelResolver resolver) implements BlockEntityRenderer<Rural.Sample, RuralRenderer.State> {
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Rural.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerBlockEntityRenderer(Rural.TYPE.get(), ctx -> new RuralRenderer(ctx.itemModelResolver()));
    }
    static class State extends BlockEntityRenderState {
        final ItemStackRenderState[] icons = java.util.stream.Stream.generate(ItemStackRenderState::new).limit(4).toArray(ItemStackRenderState[]::new);
        boolean cloth, table, cart, stove, prep;
        boolean crate;
        float angle, cut, heat;
        boolean cooking;
        MovingBlockRenderState blade, handle, rivet;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(Rural.Sample sample, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(sample, state, partial, camera, overlay);
        state.stove = sample.getBlockState().is(Rural.STOVE.get());
        state.prep = sample.getBlockState().is(Rural.PREP.get());
        state.table = state.stove || state.prep || sample.getBlockState().is(Rural.TABLE.get());
        state.cloth = sample.getBlockState().getValueOrElse(Linen.CLOTH, false);
        state.cart = sample.getBlockState().is(Rural.CART.get());
        state.crate = state.cart || sample.getBlockState().is(Rural.CRATE.get());
        // GuideME scenes use their own level type.
        var level = sample.getLevel();
        state.cooking = state.stove && sample.getBlockState().getValue(BlockStateProperties.LIT);
        state.heat = (level.getGameTime() % 40 + partial) * (float)Math.PI / 20;
        state.cut = -1;
        if (state.prep && sample.cutUntil > level.getGameTime() && level instanceof net.minecraft.client.multiplayer.ClientLevel client) {
            state.cut = Math.max(0, 1 - (sample.cutUntil - level.getGameTime() - partial) / Kitchen.CUT_TICKS);
            state.blade = part(client, state, Blocks.IRON_BLOCK);
            state.handle = part(client, state, Blocks.DARK_OAK_PLANKS);
            state.rivet = part(client, state, Blocks.COPPER_BLOCK);
        }
        state.angle = -sample.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        for (int i = 0; i < sample.items.size(); i++)
            resolver.updateForTopItem(state.icons[i], sample.items.get(i), ItemDisplayContext.ON_SHELF, sample.getLevel(), null, 0);
    }
    private static MovingBlockRenderState part(net.minecraft.client.multiplayer.ClientLevel level, State s,
                                               net.minecraft.world.level.block.Block block) {
        var part = new MovingBlockRenderState();
        part.blockPos = part.randomSeedPos = s.blockPos;
        part.blockState = block.defaultBlockState();
        part.biome = level.getBiome(s.blockPos);
        part.lightEngine = level.getLightEngine();
        part.cardinalLighting = level.cardinalLighting();
        return part;
    }

    private static void knife(State s, PoseStack pose, SubmitNodeCollector nodes) {
        float lift = (float)Math.abs(Math.cos(s.cut * Math.PI * 4));
        pose.pushPose();
        pose.translate(.5, 1.025 + .28 * lift, .5);
        pose.mulPose(Axis.YP.rotationDegrees(s.angle));
        pose.translate(0, 0, (s.cut - .5) * .68);
        pose.mulPose(Axis.ZP.rotationDegrees(-12 * lift));
        pose.scale(.0625f,.0625f,.0625f);
        box(pose,nodes,s.blade,-6,0,-.35f,10,2.6f,.7f);
        box(pose,nodes,s.blade,-7,.8f,-.35f,1,1.8f,.7f);
        box(pose,nodes,s.handle,4,1,-.7f,5,1.7f,1.4f);
        box(pose,nodes,s.rivet,4,1,-.8f,.8f,1.8f,1.6f);
        box(pose,nodes,s.rivet,7,1.5f,-.75f,.6f,.6f,1.5f);
        pose.popPose();
    }

    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (s.cut >= 0) knife(s, pose, nodes);
        if (s.table) {
            for (int i = 0; i < 4; i++) {
                if (s.icons[i].isEmpty()) continue;
                pose.pushPose();
                var bounds = s.icons[i].getModelBoundingBox();
                // Lay flat sprites on the cloth and keep volumetric models upright.
                boolean flat = bounds.getZsize() < .2;
                if (s.stove) pose.translate(.5, 1.07, .5);
                else pose.translate(.25 + (i % 2) * .5, s.prep ? 1.005 : s.cloth ? .845 : .815, .25 + (i / 2) * .5);
                if (s.cooking) {
                    pose.translate(.035 * Math.sin(s.heat * 3), .024 * (1 + Math.sin(s.heat * 6)), 0);
                    pose.mulPose(Axis.YP.rotationDegrees(5 * (float)Math.sin(s.heat * 2)));
                }
                float scale = s.stove ? .64f : .45f;
                pose.scale(scale,scale,scale);
                if (flat) pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.translate(0, flat ? 0 : -bounds.minY, flat ? -bounds.minZ : 0);
                s.icons[i].submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                pose.popPose();
            }
            return;
        }
        if (s.icons[0].isEmpty()) return;
        pose.pushPose();
        pose.translate(.5, s.cart ? .85 : s.crate ? .72 : .65, .5);
        pose.mulPose(Axis.YP.rotationDegrees(s.angle));
        if (s.crate) pose.mulPose(Axis.XP.rotationDegrees(-30));
        else pose.translate(0,0,.17);
        float size = s.crate ? .73f : .57f;
        pose.scale(size,size,size);
        s.icons[0].submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
