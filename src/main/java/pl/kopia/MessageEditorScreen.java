package pl.kopia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Edytor fragmentu wiadomosci - przeciaganie myszka zaznacza znaki. */
public class MessageEditorScreen extends Screen {
    private final Screen parent;
    private final String key;
    private final String sample;
    private int selectionStart;
    private int selectionEnd;
    private boolean selecting;

    public MessageEditorScreen(Screen parent, String key) {
        super(Text.literal("Wybierz fragment wiadomości"));
        this.parent = parent;
        this.key = key;
        this.sample = ServerMessages.sample(key);
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz fragment"), b -> {
            ServerMessages.saveSelection(key, sample, selectionStart, selectionEnd);
            if (client != null) client.setScreen(parent);
        }).dimensions(x, height - 32, 110, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cały tekst"), b -> {
            ServerMessages.clearSelection(key);
            if (client != null) client.setScreen(parent);
        }).dimensions(x + 115, height - 32, 80, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wstecz"), b -> close())
                .dimensions(x + 200, height - 32, 100, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                "Przytrzymaj lewy przycisk i przeciągnij po znakach, które mają zostać.",
                width / 2, 32, 0xBBBBBB);

        TextMetrics metrics = metrics();
        int left = Math.min(selectionStart, selectionEnd);
        int right = Math.max(selectionStart, selectionEnd);
        if (right > left) {
            int selX1 = metrics.x + Math.round(textRenderer.getWidth(sample.substring(0, left)) * metrics.scale);
            int selX2 = metrics.x + Math.round(textRenderer.getWidth(sample.substring(0, right)) * metrics.scale);
            context.fill(selX1, metrics.y - 3, Math.max(selX1 + 1, selX2), metrics.y + 13, 0xA06080FF);
        }

        context.getMatrices().push();
        context.getMatrices().translate(metrics.x, metrics.y, 0);
        context.getMatrices().scale(metrics.scale, metrics.scale, 1f);
        context.drawText(textRenderer, sample, 0, 0, 0xFFFFFFFF, true);
        context.getMatrices().pop();

        String preview = right > left ? sample.substring(left, right) : "(brak zaznaczenia - zostanie cały tekst)";
        context.drawCenteredTextWithShadow(textRenderer,
                textRenderer.trimToWidth("Wybrano: " + preview, width - 20), width / 2, metrics.y + 28, 0xFFFFAA55);
        context.drawCenteredTextWithShadow(textRenderer,
                "Pełna liczba, np. 34.6, będzie działać również dla 0 lub 11.4.",
                width / 2, metrics.y + 44, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0) return false;

        TextMetrics metrics = metrics();
        if (mouseY < metrics.y - 5 || mouseY > metrics.y + 15
                || mouseX < metrics.x || mouseX > metrics.x + metrics.width) return false;

        selecting = true;
        selectionStart = selectionEnd = indexAt(mouseX, metrics);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (selecting) {
            selectionEnd = indexAt(mouseX, metrics());
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (selecting && button == 0) {
            selectionEnd = indexAt(mouseX, metrics());
            selecting = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private record TextMetrics(int x, int y, float scale, int width) {}

    private TextMetrics metrics() {
        int maxTextWidth = Math.max(20, width - 32);
        int rawWidth = textRenderer.getWidth(sample);
        float scale = rawWidth <= maxTextWidth ? 1f : (float) maxTextWidth / rawWidth;
        int x = (int) ((width - rawWidth * scale) / 2f);
        int y = Math.max(65, height / 2 - 4);
        return new TextMetrics(x, y, scale, Math.round(rawWidth * scale));
    }

    private int indexAt(double mouseX, TextMetrics metrics) {
        double localX = (mouseX - metrics.x) / metrics.scale;
        int index = 0;
        while (index < sample.length()) {
            int codePoint = sample.codePointAt(index);
            int next = index + Character.charCount(codePoint);
            int midpoint = textRenderer.getWidth(sample.substring(0, index))
                    + textRenderer.getWidth(new String(Character.toChars(codePoint))) / 2;
            if (localX < midpoint) return index;
            index = next;
        }
        return sample.length();
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
