package pl.kopia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Zaznaczanie, przesuwanie i powiekszanie kopii. */
public class KopiaScreen extends Screen {
    private static final int HANDLE = 6;
    private static final int REMOVE_BUTTON = 7;
    private static Region activeRegion;

    private boolean selecting;
    private boolean dragging;
    private double startX, startY, endX, endY;

    private Region grabbed;
    private boolean resizing;
    private double grabX, grabY;

    public KopiaScreen() {
        super(Text.literal("Kopia Ekranu"));
        if (activeRegion == null && !Regions.LIST.isEmpty()) {
            activeRegion = Regions.LIST.get(Regions.LIST.size() - 1);
        }
        if (activeRegion != null && !Regions.LIST.contains(activeRegion)) activeRegion = null;
    }

    private void beginSelection() {
        selecting = true;
        ScreenCopy.freeze();
        HudText.freeze();
        clearAndInit();
    }

    @Override
    protected void init() {
        if (selecting) return;

        int x = width / 2 - 132;
        addDrawableChild(ButtonWidget.builder(Text.literal("Zaznacz"), b -> beginSelection())
                .dimensions(x, 10, 78, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Usuń wszystko"), b -> {
            Regions.LIST.clear();
            activeRegion = null;
            Regions.save();
        }).dimensions(x + 84, 10, 104, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(x + 194, 10, 78, 20).build());
        addDrawableChild(ButtonWidget.builder(numberToggleLabel(), b -> {
            KopiaConfig.moveNumberAbove = !KopiaConfig.moveNumberAbove;
            KopiaConfig.save();
            clearAndInit();
        }).dimensions(width / 2 - 95, 36, 190, 20).build());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (selecting) {
            if (button == 0) {
                dragging = true;
                startX = endX = mouseX;
                startY = endY = mouseY;
            }
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        if (button == 0) {
            Region remove = removeButtonAt(mouseX, mouseY);
            if (remove != null) {
                Regions.LIST.remove(remove);
                if (activeRegion == remove) {
                    activeRegion = Regions.LIST.isEmpty()
                            ? null : Regions.LIST.get(Regions.LIST.size() - 1);
                }
                Regions.save();
                return true;
            }
        }

        Region r = regionAt(mouseX, mouseY);
        if (r == null) return false;

        if (button == 0) {
            activeRegion = r;
            grabbed = r;
            resizing = mouseX >= right(r) - HANDLE && mouseY >= bottom(r) - HANDLE;
            grabX = mouseX - r.x * width;
            grabY = mouseY - r.y * height;
            Regions.LIST.remove(r);
            Regions.LIST.add(r);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            endX = clamp(mouseX, 0, width);
            endY = clamp(mouseY, 0, height);
            return true;
        }
        if (grabbed != null) {
            if (resizing) {
                double scaleX = (mouseX - grabbed.x * width) / (grabbed.srcW * width);
                double scaleY = (mouseY - grabbed.y * height) / (grabbed.srcH * height);
                grabbed.scale = (float) clamp(Math.max(scaleX, scaleY), 0.25, 10);
            } else {
                grabbed.x = (float) (clamp(mouseX - grabX, 0, width - 10) / width);
                grabbed.y = (float) (clamp(mouseY - grabY, 0, height - 10) / height);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging && button == 0) {
            endX = clamp(mouseX, 0, width);
            endY = clamp(mouseY, 0, height);
            dragging = false;
            selecting = false;
            createRegion();
            ScreenCopy.unfreeze();
            HudText.unfreeze();
            clearAndInit();
            return true;
        }
        if (grabbed != null) {
            grabbed = null;
            Regions.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Region r = selecting ? null : regionAt(mouseX, mouseY);
        if (r == null) return false;
        activeRegion = r;
        r.scale = (float) clamp(r.scale * (vertical > 0 ? 1.1 : 1 / 1.1), 0.25, 10);
        Regions.save();
        return true;
    }

    private void createRegion() {
        double x = Math.min(startX, endX);
        double y = Math.min(startY, endY);
        double w = Math.abs(endX - startX);
        double h = Math.abs(endY - startY);
        if (w < 4 || h < 4) return;

        Region r = new Region();
        r.srcX = (float) (x / width);
        r.srcY = (float) (y / height);
        r.srcW = (float) (w / width);
        r.srcH = (float) (h / height);
        r.x = 0.5f - r.srcW / 2;
        r.y = 0.5f - r.srcH / 2;
        Regions.LIST.add(r);
        activeRegion = r;
        Regions.save();
    }

    private double right(Region r) {
        return (r.x + r.srcW * r.scale) * width;
    }

    private double bottom(Region r) {
        return (r.y + r.srcH * r.scale) * height;
    }

    private Region removeButtonAt(double mouseX, double mouseY) {
        for (int i = Regions.LIST.size() - 1; i >= 0; i--) {
            Region r = Regions.LIST.get(i);
            double centerX = right(r);
            double centerY = r.y * height;
            if (mouseX >= centerX - REMOVE_BUTTON && mouseX <= centerX + REMOVE_BUTTON
                    && mouseY >= centerY - REMOVE_BUTTON && mouseY <= centerY + REMOVE_BUTTON) {
                return r;
            }
        }
        return null;
    }

    private Region regionAt(double mouseX, double mouseY) {
        for (int i = Regions.LIST.size() - 1; i >= 0; i--) {
            Region r = Regions.LIST.get(i);
            if (mouseX >= r.x * width && mouseX <= right(r)
                    && mouseY >= r.y * height && mouseY <= bottom(r)) {
                return r;
            }
        }
        return null;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static Text numberToggleLabel() {
        return Text.literal("Liczba nad nickiem: " + (KopiaConfig.moveNumberAbove ? "ON" : "OFF"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (selecting) {
            ScreenCopy.drawFrozen(context);
        } else {
            for (Region r : Regions.LIST) {
                ScreenCopy.draw(context, r);
                int x1 = (int) (r.x * width);
                int y1 = (int) (r.y * height);
                int x2 = (int) right(r);
                int y2 = (int) bottom(r);
                int border = r == activeRegion ? 0xFFFF3030 : 0xFFFFFFFF;
                context.drawBorder(x1, y1, x2 - x1, y2 - y1, border);
                context.fill(x2 - HANDLE, y2 - HANDLE, x2, y2, 0xFFFFFF55);

                // Krzyzyk usuwania znajduje sie przy gornej krawedzi kazdej ramki.
                context.fill(x2 - REMOVE_BUTTON, y1 - REMOVE_BUTTON,
                        x2 + REMOVE_BUTTON, y1 + REMOVE_BUTTON, 0xFFE53935);
                context.drawText(textRenderer, "×", x2 - 4, y1 - 6, 0xFFFFFFFF, true);
            }
        }

        super.render(context, mouseX, mouseY, delta);

        if (dragging) {
            int x = (int) Math.min(startX, endX);
            int y = (int) Math.min(startY, endY);
            int w = (int) Math.abs(endX - startX);
            int h = (int) Math.abs(endY - startY);
            context.fill(x, y, x + w, y + h, 0x3055FF55);
            context.drawBorder(x, y, w, h, 0xFF55FF55);
        }

        String hint = selecting
                ? "Ekran jest zamrożony — przeciągnij, aby zaznaczyć fragment"
                : "Zaznacz fragment ekranu, przesuń ramkę lub kliknij ×, aby ją usunąć";
        context.drawCenteredTextWithShadow(textRenderer, hint, width / 2, selecting ? 10 : 64, 0xFFFFFF);
    }

    @Override
    public void close() {
        selecting = false;
        dragging = false;
        ScreenCopy.unfreeze();
        HudText.unfreeze();
        Regions.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
