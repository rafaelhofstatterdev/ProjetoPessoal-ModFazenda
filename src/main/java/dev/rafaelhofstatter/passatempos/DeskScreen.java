package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;

final class DeskScreen extends SeedScreens.Panel<DeskMenu> {
    private final PreviewCamera camera = new PreviewCamera();
    private boolean expanded, dragging;
    private Button craft, reset, rotate, back;
    private final java.util.Map<net.minecraft.world.item.Item, Integer> parts = Blueprint.required();

    DeskScreen(DeskMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 308, 232);
        inventoryLabelX = 13;
    }

    @Override protected void init() {
        super.init();
        craft = addRenderableWidget(Button.builder(Component.translatable("desk.passatempos.craft"), b ->
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0))
            .bounds(leftPos + 187, topPos + 201, 108, 20).build());
        reset = control("reset", -146, camera::reset);
        rotate = control("pause", -48, () -> {
            camera.toggle();
            updateControls();
        });
        back = control("back", 50, () -> expand(false));
        updateControls();
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        g.fill(11, 29, 137, 129, 0xff193849);
        for (int x = 14; x < 137; x += 9) g.verticalLine(x, 29, 128, 0xff24495a);
        for (int y = 32; y < 129; y += 9) g.horizontalLine(11, 136, y, 0xff24495a);
        g.fill(11, 29, 137, 41, LEAF);
        g.centeredText(font, label("crops"), 74, 31, CREAM);
        g.centeredText(font, label("open"), 74, 118, CREAM);
        preview(g, leftPos+11, topPos+42, 126, 74);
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

    private Component label(String key) { return Component.translatable("desk.passatempos." + key); }

    private Button control(String key, int offset, Runnable action) {
        return addRenderableWidget(Button.builder(label(key), b -> action.run())
            .bounds(width / 2 + offset, height - 29, 96, 20).build());
    }

    private void updateControls() {
        craft.visible = !expanded;
        reset.visible = rotate.visible = back.visible = expanded;
        rotate.setMessage(label(camera.running ? "pause" : "resume"));
    }

    private void expand(boolean value) {
        expanded = value;
        dragging = false;
        setFocused(null);
        updateControls();
    }

    private void preview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        float scale = Math.min(w/20f, h/17f) * (expanded ? camera.zoom : 1);
        g.submitPictureInPictureRenderState(new GreenhouseRenderer.View(x,y,x+w,y+h,scale,camera.angle(),camera.pitch));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (!expanded) {
            super.extractBackground(g, mx, my, delta);
            return;
        }
        g.fill(0,0,width,height,0xff122a37);
        for (int x=0;x<width;x+=16) g.verticalLine(x,27,height-48,0xff1c3a49);
        for (int y=28;y<height-48;y+=16) g.horizontalLine(0,width,y,0xff1c3a49);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (!expanded) {
            super.extractRenderState(g,mx,my,delta);
            return;
        }
        g.centeredText(font,Component.translatable("item.passatempos.greenhouse_plan"),width/2,10,CREAM);
        preview(g,4,26,width-8,height-74);
        g.centeredText(font,label("help"),width/2,height-44,0xffb7e6db);
        for (Button b : new Button[]{reset,rotate,back}) b.extractRenderState(g,mx,my,delta);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (!expanded) {
            if (e.button()==0 && menu.getCarried().isEmpty() && e.x()>=leftPos+11 && e.x()<leftPos+137
                    && e.y()>=topPos+29 && e.y()<topPos+129) {
                expand(true);
                return true;
            }
            return super.mouseClicked(e,twice);
        }
        for (Button b : new Button[]{reset,rotate,back}) if (b.mouseClicked(e,twice)) return true;
        dragging = e.button()==0 && e.y()>=26 && e.y()<height-48;
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        if (!expanded) return super.mouseDragged(e,dx,dy);
        if (dragging) {
            camera.drag(dx,dy);
            updateControls();
        }
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        dragging = false;
        return expanded || super.mouseReleased(e);
    }

    @Override public boolean mouseScrolled(double x,double y,double sx,double sy) {
        if (!expanded) return super.mouseScrolled(x,y,sx,sy);
        camera.scroll(sy);
        updateControls();
        return true;
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (!expanded) return super.keyPressed(e);
        if (e.key()==256 || minecraft.options.keyInventory.matches(e)) expand(false);
        return true;
    }
}
