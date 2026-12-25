package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.vertex.PoseStack;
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
        event.registerBlockEntityRenderer(Rural.TYPE.get(), ctx -> new RuralRenderer(ctx.itemModelResolver()));
    }
    static class State extends BlockEntityRenderState {
        final ItemStackRenderState icon = new ItemStackRenderState();
        boolean crate;
        float angle;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(Rural.Sample sample, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(sample, state, partial, camera, overlay);
        state.crate = sample.getBlockState().is(Rural.CRATE.get());
        state.angle = -sample.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        resolver.updateForTopItem(state.icon, sample.item, ItemDisplayContext.ON_SHELF, sample.getLevel(), null, 0);
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (s.icon.isEmpty()) return;
        pose.pushPose();
        pose.translate(.5, s.crate ? .72 : .65, .5);
        pose.mulPose(Axis.YP.rotationDegrees(s.angle));
        if (s.crate) pose.mulPose(Axis.XP.rotationDegrees(-30));
        else pose.translate(0,0,.17);
        float size = s.crate ? .73f : .57f;
        pose.scale(size,size,size);
        s.icon.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
