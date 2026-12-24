package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.joml.Matrix3x2f;

final class DeskScreen extends SeedScreens.Panel<DeskMenu> {
    private final long opened = System.nanoTime();
    private final java.util.Map<net.minecraft.world.item.Item, Integer> parts = Blueprint.required();

    DeskScreen(DeskMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 308, 232);
        inventoryLabelX = 13;
    }

    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("desk.passatempos.craft"), b ->
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0))
            .bounds(leftPos + 187, topPos + 201, 108, 20).build());
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        g.fill(11, 29, 137, 129, 0xff193849);
        for (int x = 14; x < 137; x += 9) g.verticalLine(x, 29, 128, 0xff24495a);
        for (int y = 32; y < 129; y += 9) g.horizontalLine(11, 136, y, 0xff24495a);
        preview(g, (System.nanoTime() - opened) / 4e9 + 0.35);
        g.text(font, Component.translatable("item.passatempos.greenhouse_plan"), 145, 30, LEAF, false);
        g.text(font, Component.translatable("desk.passatempos.size"), 145, 42, INK, false);
        g.text(font, Component.translatable("desk.passatempos.bonus"), 145, 54, LEAF, false);
        int y = 66;
        for (var e : parts.entrySet()) {
            var item = e.getKey();
            var label = Component.translatable("desk.passatempos." + item.getDescriptionId());
            int have = menu.stored(item);
            String count = have + "/" + e.getValue();
            g.item(item.getDefaultInstance(), 144, y);
            g.text(font, label, 163, y+4, INK, false);
            g.text(font, count, 296-font.width(count), y+4, have >= e.getValue() ? LEAF : 0xff963d21, false);
            y += 16;
        }
        g.text(font, Component.translatable("desk.passatempos.storage"), 187, 138, INK, false);
        g.text(font, Component.translatable("desk.passatempos.price"), 187, 188, INK, false);
    }

    // Orthographic projection of a rotating 13 x 13 shell, with pitched roof and facade.
    private void preview(GuiGraphicsExtractor g, double angle) {
        float c = (float)Math.cos(angle), s = (float)Math.sin(angle);
        for (int i = 0; i < 4; i++) {
            float u = i == 0 ? c : i == 1 ? -s : i == 2 ? -c : s;
            float v = i == 0 ? s : i == 1 ? c : i == 2 ? -s : -c;
            if (u <= 0.001f) continue;
            var pose = g.pose();
            pose.pushMatrix();
            pose.mul(new Matrix3x2f(5.8f*u, 2.3f*v, 0, 5.3f, 74-37.7f*(u+v), 77+14.95f*(u-v)));
            g.fill(0,0,13,4,0xffa7dce2);
            for (int x=0; x<13; x++) {
                g.fill(x,0,x+1,1,0xff995d32);
                g.fill(x,3,x+1,4,0xffa16a41);
                if (x%4==0) g.fill(x,1,x+1,3,0xffc38b57);
                if (i%2==0) {
                    int h = (6-Math.abs(x-6))/2;
                    if (h>0) g.fill(x,-h,x+1,0,0xff9cc9cf);
                }
            }
            if (i==0) {
                g.fill(5,1,8,4,0xff6d3e29);
                g.fill(6,2,7,4,0xffe5b576);
                g.fill(4,2,5,3,0xff56e59e);
            }
            pose.popMatrix();
        }
        for (int side : new int[]{-1,1}) {
            float dx = 5.8f*c*side, dy = 2.3f*s*side + 2.65f;
            if ((dx*c*2.3f + dy*s*5.8f)*side <= 0) continue;
            var pose = g.pose();
            pose.pushMatrix();
            // Reverse the ridge axis on one slope to keep both visible faces front-facing.
            pose.mul(new Matrix3x2f(dx/10, dy/10, -side*s*.58f, side*c*.23f,
                74+side*37.7f*s, 59.8f-side*14.95f*c));
            g.fill(0,0,65,130,side==1 ? 0xff80b4bd : 0xffc3e6e5);
            for (int z=0; z<=130; z+=10) g.fill(0,z,65,z+2,0xff92613e);
            for (int x=0; x<=64; x+=16) g.fill(x,0,x+2,130,0xff996842);
            pose.popMatrix();
        }
    }
}
