package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The market trader and the towed cart, built from block-textured parts like the gnomes. */
final class MarketRenderer extends EntityRenderer<MarketTrader, MarketRenderer.State> {
    static void register(EntityRenderersEvent.RegisterRenderers event) { event.registerEntityRenderer(MarketTrader.TYPE.get(), MarketRenderer::new); }
    private static class Models {
        static final ItemStack BODY = GnomeRenderer.part("trader_body"), HEAD = GnomeRenderer.part("trader_head"), LEG = GnomeRenderer.part("trader_leg"),
            CART = GnomeRenderer.part("trader_cart"), WHEEL = GnomeRenderer.part("trader_wheel");
    }
    static class State extends EntityRenderState {
        final ItemStackRenderState body = new ItemStackRenderState(), head = new ItemStackRenderState(), leg = new ItemStackRenderState(),
            cart = new ItemStackRenderState(), wheel = new ItemStackRenderState();
        float turn, look, step, cartYaw, roll;
        Vec3 offset;
    }
    private final ItemModelResolver resolver;
    MarketRenderer(EntityRendererProvider.Context context) {
        super(context);
        resolver = context.getItemModelResolver();
        shadowRadius = .5f;
    }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(MarketTrader t) { return super.getBoundingBoxForCulling(t).inflate(3, 1, 3); }
    @Override public void extractRenderState(MarketTrader t, State s, float partial) {
        super.extractRenderState(t, s, partial);
        s.turn = Mth.rotLerp(partial, t.yBodyRotO, t.yBodyRot);
        s.look = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partial, t.yHeadRotO, t.yHeadRot) - s.turn), -70, 70);
        s.step = Mth.cos(t.walkAnimation.position(partial) * .66f) * 45 * Math.min(1, t.walkAnimation.speed(partial));
        s.offset = t.cart == null ? null : t.cartOld.lerp(t.cart, partial).subtract(t.getPosition(partial));
        s.cartYaw = Mth.rotLerp(partial, t.yawOld, t.yaw);
        s.roll = Mth.lerp(partial, t.rollOld, t.roll);
        resolve(s.body, Models.BODY, t);
        resolve(s.head, Models.HEAD, t);
        resolve(s.leg, Models.LEG, t);
        resolve(s.cart, Models.CART, t);
        resolve(s.wheel, Models.WHEEL, t);
    }
    private void resolve(ItemStackRenderState state, ItemStack stack, MarketTrader t) { resolver.updateForTopItem(state, stack, ItemDisplayContext.NONE, t.level(), null, 0); }

    private static void draw(ItemStackRenderState part, State s, PoseStack pose, SubmitNodeCollector nodes) { part.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0); }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        // Parts are modeled around the center of a block, with their fronts to the north.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - s.turn));
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 2.1 / 16, 11 / 16., 0);
            pose.mulPose(Axis.XP.rotationDegrees(side * s.step));
            pose.translate(0, .5 - 11 / 16., 0);
            draw(s.leg, s, pose, nodes);
            pose.popPose();
        }
        pose.translate(0, .5, 0);
        draw(s.body, s, pose, nodes);
        pose.mulPose(Axis.YP.rotationDegrees(-s.look));
        draw(s.head, s, pose, nodes);
        pose.popPose();
        if (s.offset != null) {
            pose.pushPose();
            pose.translate(s.offset.x, s.offset.y, s.offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - s.cartYaw));
            pose.pushPose();
            pose.translate(0, .5, 0);
            draw(s.cart, s, pose, nodes);
            pose.popPose();
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * 10.2 / 16, 7 / 16., 1.5 / 16);
                pose.mulPose(Axis.XP.rotationDegrees(-s.roll));
                draw(s.wheel, s, pose, nodes);
                pose.popPose();
            }
            pose.popPose();
        }
        super.submit(s, pose, nodes, camera);
    }
}
