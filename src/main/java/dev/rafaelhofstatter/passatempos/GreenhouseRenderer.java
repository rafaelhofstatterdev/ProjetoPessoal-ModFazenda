package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;

public final class GreenhouseRenderer extends PictureInPictureRenderer<GreenhouseRenderer.View> {
    record View(int x0, int y0, int x1, int y1, float scale, float yaw, float pitch, Blueprint.Project project) implements PictureInPictureRenderState {
        public ScreenRectangle scissorArea() { return null; }
        public ScreenRectangle bounds() { return PictureInPictureRenderState.getBounds(x0,y0,x1,y1,null); }
    }

    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(View.class, GreenhouseRenderer::new);
    }

    private record Model(int x, int y, int z, BlockState state) {}
    private final Map<BlockState, List<BakedQuad>> geometry = new IdentityHashMap<>();
    private Object previousModels;
    private GreenhouseRenderer(MultiBufferSource.BufferSource buffers) { super(buffers); }
    @Override public Class<View> getRenderStateClass() { return View.class; }
    @Override protected String getTextureLabel() { return "Passatempos greenhouse"; }
    @Override protected float getTranslateY(int height, int guiScale) { return height / 2f; }

    @Override protected void renderToTexture(View view, PoseStack pose) {
        var game = Minecraft.getInstance();
        game.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        var models = game.getModelManager().getBlockStateModelSet();
        if (models != previousModels) {
            geometry.clear();
            previousModels = models;
        }
        pose.mulPose(Axis.XP.rotationDegrees(180 + view.pitch()));
        pose.mulPose(Axis.YP.rotationDegrees(180 + view.yaw()));
        var buffer = bufferSource.getBuffer(Sheets.cutoutBlockSheet());
        var light = new QuadInstance();
        light.setColor(-1);
        light.setLightCoords(15728880);
        light.setOverlayCoords(OverlayTexture.NO_OVERLAY);
        boolean coop = view.project()==Blueprint.Project.COOP;
        boolean mine = view.project()==Blueprint.Project.MINE;
        boolean yard = view.project()==Blueprint.Project.STABLE;
        var cells = view.project()!=Blueprint.Project.GREENHOUSE
            ? (coop ? CoopLayout.parts(Direction.SOUTH) : HallLayout.parts(view.project(),Direction.SOUTH)).stream().map(p -> {
                // The layout's x axis runs clockwise from the depth axis, as in the greenhouse plan.
                return new Model(p.x(), p.y(), p.z(), p.state());
            }).toList()
            : Greenhouse.OAK_SHELL.stream().map(c -> new Model(c.x(), c.y(), c.z(), c.state(Direction.SOUTH))).toList();
        for (var cell : cells) {
            var state = cell.state();
            if (state.is(Greenhouse.GABLED.get())) state = state.setValue(Greenhouse.LIT, true);
            var quads = geometry.computeIfAbsent(state, key -> {
                var parts = new ArrayList<BlockStateModelPart>();
                models.get(key).collectParts(RandomSource.create(42), parts);
                var faces = new ArrayList<BakedQuad>();
                for (var part : parts) {
                    faces.addAll(part.getQuads(null));
                    for (var side : Direction.values()) faces.addAll(part.getQuads(side));
                }
                return faces;
            });
            pose.pushPose();
            pose.translate(-cell.x() - .5, cell.y() - (mine ? 2 : coop ? 4 : yard ? 5 : 6), cell.z() - (mine ? 1.5 : coop ? 6 : yard ? 9 : view.project().hall() ? 7.5 : 6.5));
            for (var quad : quads) buffer.putBakedQuad(pose.last(), quad, light);
            pose.popPose();
        }
    }
}
