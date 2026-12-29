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
    private Button craft, reset, rotate, back, swap;

    DeskScreen(DeskMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 380, 232);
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
        swap = addRenderableWidget(Button.builder(label("swap"), b ->
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1))
            .bounds(leftPos + 296, topPos + 5, 58, 16).build());
        updateControls();
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        g.fill(11, 29, 137, 129, 0xff193849);
        for (int x = 14; x < 137; x += 9) g.verticalLine(x, 29, 128, 0xff24495a);
        for (int y = 32; y < 129; y += 9) g.horizontalLine(11, 136, y, 0xff24495a);
        g.fill(11, 29, 137, 41, LEAF);
        var project = menu.project();
        boolean compact = project != Blueprint.Project.GREENHOUSE;
        String prefix = compact ? project.name().toLowerCase(java.util.Locale.ROOT)+"." : "";
        g.centeredText(font, label(prefix + "crops"), 74, 31, CREAM);
        g.centeredText(font, label("open"), 74, 118, CREAM);
        preview(g, leftPos+11, topPos+42, 126, 74);
        g.text(font, plan().getHoverName(), 145, 30, LEAF, false);
        g.text(font, label(prefix + "size"), 260, 30, INK, false);
        g.text(font, label(prefix + "bonus"), 145, 42, LEAF, false);
        int index = 0;
        for (var e : Blueprint.required(project).entrySet()) {
            var item = e.getKey();
            int have = menu.stored(item);
            String count = have + "/" + e.getValue();
            int color = have >= e.getValue() ? LEAF : 0xff963d21;
            int y = compact ? 53 + index * 9 : 66 + index * 16;
            if (compact) {
                g.pose().pushMatrix();
                g.pose().translate(147, y);
                g.pose().scale(0.55f, 0.55f);
                g.item(item.getDefaultInstance(), 0, 0);
                g.pose().popMatrix();
            } else g.item(item.getDefaultInstance(), 144, y);
            int baseline = y + (compact ? 1 : 4);
            g.text(font, label(item.getDescriptionId()), 163, baseline, INK, false);
            g.text(font, count, 366-font.width(count), baseline, color, false);
            index++;
        }
        g.text(font, Component.translatable("desk.passatempos.storage"), 187, 138, INK, false);
        g.text(font, Component.translatable("desk.passatempos.price"), 187, 188, INK, false);
    }

    private Component label(String key) { return Component.translatable("desk.passatempos." + key); }

    private net.minecraft.world.item.ItemStack plan() {
        return new net.minecraft.world.item.ItemStack(menu.project().item());
    }

    private Button control(String key, int offset, Runnable action) {
        return addRenderableWidget(Button.builder(label(key), b -> action.run())
            .bounds(width / 2 + offset, height - 29, 96, 20).build());
    }

    private void updateControls() {
        craft.visible = swap.visible = !expanded;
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
        var project = menu.project();
        boolean small = project == Blueprint.Project.COOP, mine = project == Blueprint.Project.MINE;
        float scale = Math.min(w/(mine ? 10f : small ? 19f : 26f), h/(mine ? 7.5f : small ? 17f : 22f)) * (expanded ? camera.zoom : 1);
        g.submitPictureInPictureRenderState(new GreenhouseRenderer.View(x,y,x+w,y+h,scale,camera.angle(),camera.pitch,project));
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
        g.centeredText(font,plan().getHoverName(),width/2,10,CREAM);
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
