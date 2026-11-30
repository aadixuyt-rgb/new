package pl.kopia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

/** Wybor wiadomosci z serwera widocznych w okienku. */
public class MessageListScreen extends Screen {
    private final Screen parent;
    private List<Map.Entry<String, ServerMessages.Message>> entries;
    private int page;

    public MessageListScreen(Screen parent) {
        super(Text.literal("Wiadomości z serwera"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (entries == null) entries = ServerMessages.list();

        int rowWidth = Math.min(360, width - 20);
        int perPage = Math.max(1, (height - 90) / 22);
        int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = page * perPage; i < Math.min(entries.size(), (page + 1) * perPage); i++) {
            String key = entries.get(i).getKey();
            ServerMessages.Message message = entries.get(i).getValue();
            String label = (ServerMessages.isSelected(key) ? "TAK" : "NIE")
                    + " | " + message.source() + " | " + message.text().getString();
            addDrawableChild(ButtonWidget.builder(
                    Text.literal(textRenderer.trimToWidth(label, rowWidth - 10)), b -> {
                        ServerMessages.toggle(key);
                        clearAndInit();
                    }).dimensions(width / 2 - rowWidth / 2, 40 + (i - page * perPage) * 22, rowWidth, 20).build());
        }

        int x = width / 2 - 177;
        int bottom = height - 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("< Strona"), b -> {
            page--;
            clearAndInit();
        }).dimensions(x, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Odznacz"), b -> {
            ServerMessages.clearSelection();
            clearAndInit();
        }).dimensions(x + 71, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Odśwież"), b -> {
            entries = null;
            clearAndInit();
        }).dimensions(x + 142, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wstecz"), b -> close())
                .dimensions(x + 213, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Strona >"), b -> {
            page++;
            clearAndInit();
        }).dimensions(x + 284, bottom, 70, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFF);
        if (entries.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    "Brak wiadomości. Poczekaj na komunikat i kliknij Odśwież.", width / 2, 45, 0xAAAAAA);
        }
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
