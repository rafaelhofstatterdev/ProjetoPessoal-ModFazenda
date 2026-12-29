package dev.rafaelhofstatter.passatempos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class CoffeeRenderer implements BlockEntityRenderer<CoffeeStation.Work, CoffeeRenderer.State> {
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SeedShop.COFFEE_TYPE.get(), ctx -> new CoffeeRenderer());
    }

    static class State extends BlockEntityRenderState {
        int kind;
        float angle;
        final MovingBlockRenderState[] parts = new MovingBlockRenderState[4];
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(CoffeeStation.Work work, State s, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(work, s, partial, camera, overlay);
        // GuideME scenes use their own level type.
        var level = work.getLevel();
        s.kind = work.kind;
        s.angle = work.getBlockState().getValue(BlockStateProperties.LIT)
            ? (level.getGameTime() % 20 + partial) * 18f : 0;
        int i = 0;
        for (Block block : new Block[]{Blocks.COPPER_BLOCK, Blocks.IRON_BLOCK, Blocks.STRIPPED_SPRUCE_LOG, Blocks.POLISHED_DEEPSLATE}) {
            var part = new MovingBlockRenderState();
            part.blockPos = part.randomSeedPos = s.blockPos;
            part.blockState = block.defaultBlockState();
            if (level instanceof net.minecraft.client.multiplayer.ClientLevel client) {
                part.biome = client.getBiome(s.blockPos);
                part.lightEngine = client.getLightEngine();
                part.cardinalLighting = client.cardinalLighting();
            }
            s.parts[i++] = part;
        }
    }

    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        pose.pushPose();
        pose.scale(.0625f,.0625f,.0625f);
        pose.translate(8,0,8);
        if (s.kind == 0) {
            pose.translate(0,10,0);
            pose.mulPose(Axis.ZP.rotationDegrees(s.angle));
            for (int i=0; i<4; i++) {
                box(pose,nodes,s.parts[0],-1.25f,-3,-5,2.5f,6,10);
                pose.mulPose(Axis.ZP.rotationDegrees(45));
            }
            box(pose,nodes,s.parts[1],-1,-1,-6,2,2,12);
            box(pose,nodes,s.parts[3],-.5f,1,-5.2f,1,1,10.4f);
        } else if (s.kind == 1) {
            pose.mulPose(Axis.YP.rotationDegrees(s.angle));
            box(pose,nodes,s.parts[1],-1,13,-1,8,1,2);
            box(pose,nodes,s.parts[2],5,14,-1,2,2,2);
        } else {
            pose.translate(0,Math.cos(Math.toRadians(s.angle))-.95,0);
            box(pose,nodes,s.parts[0],-2,10,-2,4,2,4);
            box(pose,nodes,s.parts[1],-1,9,-1,2,1,2);
        }
        pose.popPose();
    }

    static void box(PoseStack pose, SubmitNodeCollector nodes, MovingBlockRenderState part,
                            float x,float y,float z,float w,float h,float depth) {
        pose.pushPose();
        pose.translate(x,y,z);
        pose.scale(w,h,depth);
        nodes.submitMovingBlock(pose,part);
        pose.popPose();
    }
}
