package pl.kopia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

/** Wybor napisow widocznych w kopii. */
public class TextListScreen extends Screen {
    private final Screen parent;
    private List<Map.Entry<String, TextFilter.Seen>> entries;
    private int page;

    public TextListScreen(Screen parent) {
        super(Text.literal("Napisy w kopii"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (entries == null) entries = TextFilter.list();

        int rowWidth = Math.min(360, width - 20);
        int perPage = Math.max(1, (height - 90) / 22);
        int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int x = width / 2 - 155;
        addButton(x, 24, 100, "Wszystkie TAK", () -> TextFilter.setAll(true));
        addButton(x + 105, 24, 100, "Wszystkie NIE", () -> TextFilter.setAll(false));
        addButton(x + 210, 24, 100, "Serca: " + yesNo(TextFilter.settings.showHearts), () -> {
            TextFilter.settings.showHearts = !TextFilter.settings.showHearts;
            TextFilter.save();
        });

        for (int i = page * perPage; i < Math.min(entries.size(), (page + 1) * perPage); i++) {
            String key = entries.get(i).getKey();
            TextFilter.Seen seen = entries.get(i).getValue();
            String label = yesNo(TextFilter.isVisible(key)) + " | " + seen.source + " | " + seen.sample;
            addButton(width / 2 - rowWidth / 2, 50 + (i - page * perPage) * 22, rowWidth,
                    textRenderer.trimToWidth(label, rowWidth - 10), () -> TextFilter.toggle(key));
        }

        int bottom = height - 28;
        addButton(x, bottom, 100, "< Strona", () -> page--);
        addButton(x + 105, bottom, 100, "Wstecz", null);
        addButton(x + 210, bottom, 100, "Strona >", () -> page++);
    }

    /** action == null oznacza powrot */
    private void addButton(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            if (action == null) {
                close();
            } else {
                action.run();
                clearAndInit();
            }
        }).dimensions(x, y, w, 20).build());
    }

    private static String yesNo(boolean value) {
        return value ? "TAK" : "NIE";
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFF);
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
