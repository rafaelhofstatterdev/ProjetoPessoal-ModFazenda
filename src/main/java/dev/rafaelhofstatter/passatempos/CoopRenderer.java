package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Nest plates, plus the seeds in the feeder and the eggs in the basket. */
record CoopRenderer(ItemModelResolver resolver) implements BlockEntityRenderer<CoopStorage, CoopRenderer.State> {
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SeedShop.COOP_TYPE.get(), ctx -> new CoopRenderer(ctx.itemModelResolver()));
    }
    static class State extends BlockEntityRenderState {
        final ItemStackRenderState[] icons = java.util.stream.Stream.generate(ItemStackRenderState::new)
            .limit(9).toArray(ItemStackRenderState[]::new);
        FormattedCharSequence plate;
        int width;
        float angle;
        double height;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(CoopStorage box, State s, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(box,s,partial,camera,overlay);
        var state=box.getBlockState();
        s.angle=-state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        s.plate=null;
        if ((state.is(SeedShop.NEST.get()) || state.is(SeedShop.BED.get())) && box.number>0) {
            var name=state.is(SeedShop.BED.get()) ? net.minecraft.network.chat.Component.literal(box.number+" · "+box.label) : Coop.name(box.number,box.label);
            s.plate=name.getVisualOrderText();
            s.width=Minecraft.getInstance().font.width(name);
        }
        boolean feed=state.is(SeedShop.FEED.get()), eggs=state.is(SeedShop.EGGS.get());
        s.height=feed ? .64 : .5;
        for (int i=0;i<9;i++) {
            s.icons[i].clear();
            if ((feed||eggs) && !box.getItem(i).isEmpty())
                resolver.updateForTopItem(s.icons[i],box.getItem(i),ItemDisplayContext.GROUND,box.getLevel(),null,i);
        }
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (s.plate!=null) {
            pose.pushPose();
            pose.translate(.5,.21,.5);
            pose.mulPose(Axis.YP.rotationDegrees(s.angle));
            pose.translate(0,0,.51);
            float scale=Math.min(1/96f,.8f/Math.max(1,s.width));
            pose.scale(scale,-scale,scale);
            nodes.submitText(pose,-s.width/2f,-4,s.plate,false,Font.DisplayMode.POLYGON_OFFSET,s.lightCoords,
                0xff493122,0xffffefc7,0);
            pose.popPose();
        }
        for (int i=0;i<9;i++) {
            if (s.icons[i].isEmpty()) continue;
            pose.pushPose();
            pose.translate(.28+(i%3)*.22,s.height,.28+(i/3)*.22);
            pose.scale(.6f,.6f,.6f);
            s.icons[i].submit(pose,nodes,s.lightCoords,OverlayTexture.NO_OVERLAY,0);
            pose.popPose();
        }
    }
}
