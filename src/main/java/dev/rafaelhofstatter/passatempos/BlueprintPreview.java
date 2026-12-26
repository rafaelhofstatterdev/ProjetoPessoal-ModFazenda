package dev.rafaelhofstatter.passatempos;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

public final class BlueprintPreview {
    private static final List<Component> lines = new ArrayList<>();

    private static boolean held;

    // A held use key repeats in Minecraft. Require a release before confirmation.
    public static void input(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (!event.isUseItem() || player == null || !(player.getItemInHand(event.getHand()).getItem() instanceof Blueprint)) return;
        if (held) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
        held = true;
    }

    public static void tick(ClientTickEvent.Post event) {
        lines.clear();
        var game = Minecraft.getInstance();
        var player = game.player;
        if (!game.options.keyUse.isDown()) held = false;
        var level = game.level;
        if (player == null || level == null || game.screen != null || !player.isHolding(item -> item.getItem() instanceof Blueprint)) return;
        var stack = player.getMainHandItem().getItem() instanceof Blueprint ? player.getMainHandItem() : player.getOffhandItem();
        var site = Blueprint.pinned(stack, level);
        boolean pinned = site != null;
        if (!pinned) {
            if (!(game.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK ||
                hit.getDirection() != Direction.UP) {
                lines.add(Component.translatable("plan.passatempos.hint"));
                return;
            }
            site = new Blueprint.Site(hit.getBlockPos().above(), player.getDirection());
        }
        var obstacles = new ArrayList<BlockPos>();
        var project = Blueprint.Project.of(stack);
        var steps = Blueprint.steps(project, site.front(), site.inward());
        for (var step : steps) if (!Blueprint.clear(level, step.pos(), step.support())) obstacles.add(step.pos());
        boolean close = player.blockPosition().closerThan(site.front(), 24);
        boolean clear = obstacles.isEmpty() && close;
        int tint = clear ? 0x39efac : 0xff6257;
        lines.add(Component.translatable("plan.passatempos." + (pinned ? "fixed" : "aim")).withColor(tint));
        if (!close) lines.add(Component.translatable("plan.passatempos.far"));
        if (!obstacles.isEmpty()) lines.add(Component.translatable("plan.passatempos.obstacles", obstacles.size(),
            obstacles.getFirst().toShortString()).withColor(0xffab72));
        if (!player.hasInfiniteMaterials()) Blueprint.required(project).forEach((item, count) -> {
            int held = Blueprint.available(player.getInventory().getNonEquipmentItems(), item);
            lines.add(Component.literal(held + "/" + count + "  ").append(new ItemStack(item).getHoverName())
                .withColor(held >= count ? 0xc9ffcc : 0xffbd85));
        });
        if (!close) return;
        if (project==Blueprint.Project.GREENHOUSE) {
            var center=site.front().relative(site.inward(),Greenhouse.RADIUS);
            var source=center.below();
            var area=new AABB(center).inflate(Irrigation.SPRINKLER_RADIUS,0,Irrigation.SPRINKLER_RADIUS);
            Gizmos.cuboid(new AABB(area.minX,area.minY+.025,area.minZ,area.maxX,area.minY+.075,area.maxZ),
                GizmoStyle.strokeAndFill(0xff42caff,2,0x322db4ff)).setAlwaysOnTop();
            Gizmos.cuboid(new AABB(center).deflate(.12),GizmoStyle.strokeAndFill(0xffffdf65,3,0x8affc231)).setAlwaysOnTop();
            lines.add(Component.translatable("plan.passatempos.sprinkler",source.toShortString()).withColor(0x70dcff));
        }
        for (var step : steps) {
            if (step.roof() != null) roof(step.pos(), site.inward(), step.roof(), tint);
            else Gizmos.cuboid(new AABB(step.pos()).deflate(0.012),
                GizmoStyle.strokeAndFill(0x66000000 | tint, 1f, (step.frame() ? 0x35000000 : 0x14000000) | tint));
        }
        for (var pos : obstacles)
            Gizmos.cuboid(new AABB(pos).inflate(0.015), GizmoStyle.strokeAndFill(0xffffcf38, 3, 0xc0ff3424)).setAlwaysOnTop();
    }

    private static void roof(BlockPos pos, Direction inward, int x, int tint) {
        var right = Vec3.atLowerCornerOf(inward.getClockWise().getUnitVec3i());
        var depth = Vec3.atLowerCornerOf(inward.getUnitVec3i());
        var corner = Vec3.atBottomCenterOf(pos).subtract(right.scale(0.5)).subtract(depth.scale(0.5));
        double low = x == 0 ? 0.35 : 0;
        var a = corner.add(0, low + (x > 0 ? 1 : 0), 0);
        var b = corner.add(right).add(0, low + (x < 0 ? 1 : 0), 0);
        var style = GizmoStyle.strokeAndFill(0x99000000 | tint, 1, 0x41000000 | tint);
        Gizmos.rect(a, b, b.add(depth), a.add(depth), style);
        Gizmos.rect(a.add(depth), b.add(depth), b, a, style);
    }

    public static void hud(RenderGuiEvent.Post event) {
        var game = Minecraft.getInstance();
        if (lines.isEmpty() || game.options.hideGui || game.screen != null) return;
        var g = event.getGuiGraphics();
        int width = lines.stream().mapToInt(game.font::width).max().orElse(0);
        g.fill(6, 6, 18 + width, 15 + lines.size() * 11, 0xd0152424);
        for (int i = 0; i < lines.size(); i++) g.text(game.font, lines.get(i), 12, 11 + 11*i, -1, false);
    }
}
