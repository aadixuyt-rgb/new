package pl.kopia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Lista wiadomosci odebranych z serwera. Dwuklik wybiera tekst dla kopii. */
public class MessageListScreen extends Screen {
    private final Screen parent;
    private Region targetRegion;
    private List<String> entries;
    private int page;
    private String lastClickedKey;
    private long lastClickTime;

    public MessageListScreen(Screen parent, Region targetRegion) {
        super(Text.literal("Wiadomości serwera"));
        this.parent = parent;
        this.targetRegion = targetRegion;
    }

    @Override
    protected void init() {
        if (entries == null) entries = ServerMessages.keys();

        int rowWidth = Math.min(500, width - 20);
        int perPage = Math.max(1, (height - 105) / 26);
        int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int first = page * perPage;
        for (int i = first; i < Math.min(entries.size(), first + perPage); i++) {
            String key = entries.get(i);
            String label = ServerMessages.source(key) + " | " + ServerMessages.sample(key);
            label = textRenderer.trimToWidth(label, rowWidth - 44);
            final String messageKey = key;
            int y = 44 + (i - first) * 26;

            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> clickMessage(messageKey))
                    .dimensions(width / 2 - rowWidth / 2, y, rowWidth - 28, 22).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("✎"), b -> {
                if (client != null) client.setScreen(new MessageEditorScreen(this, messageKey));
            }).dimensions(width / 2 + rowWidth / 2 - 25, y, 25, 22).build());
        }

        int x = width / 2 - 185;
        int bottom = height - 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            page--;
            clearAndInit();
        }).dimensions(x, bottom, 36, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Odłącz"), b -> {
            if (targetRegion != null) {
                targetRegion.serverMessageKey = null;
                targetRegion.serverTextOnly = true;
                Regions.save();
            }
            clearAndInit();
        }).dimensions(x + 40, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Odśwież"), b -> {
            entries = ServerMessages.keys();
            clearAndInit();
        }).dimensions(x + 114, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wstecz"), b -> close())
                .dimensions(x + 188, bottom, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            page++;
            clearAndInit();
        }).dimensions(x + 262, bottom, 36, 20).build());
    }

    private void clickMessage(String key) {
        long now = System.currentTimeMillis();
        if (key.equals(lastClickedKey) && now - lastClickTime <= 450) {
            assignMessage(key);
            lastClickedKey = null;
            lastClickTime = 0;
        } else {
            lastClickedKey = key;
            lastClickTime = now;
        }
    }

    private void assignMessage(String key) {
        if (targetRegion == null || !Regions.LIST.contains(targetRegion)) {
            targetRegion = new Region();
            targetRegion.srcX = 0f;
            targetRegion.srcY = 0f;
            targetRegion.srcW = 1f;
            targetRegion.srcH = 1f;
            targetRegion.x = 0.25f;
            targetRegion.y = 0.25f;
            targetRegion.scale = 0.5f;
            Regions.LIST.add(targetRegion);
        }
        targetRegion.serverTextOnly = true;
        targetRegion.serverMessageKey = key;
        KopiaScreen.setActiveRegion(targetRegion);
        Regions.save();
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                "Dwuklik wybiera napis. Ołówek pozwala zaznaczyć fragment, np. samą liczbę.",
                width / 2, 27, 0xBBBBBB);

        if (entries.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    "Brak zapisanych komunikatów. Poczekaj na komunikat i kliknij Odśwież.",
                    width / 2, 55, 0xAAAAAA);
        }

        if (targetRegion != null && targetRegion.serverMessageKey != null) {
            int rowWidth = Math.min(500, width - 20);
            int perPage = Math.max(1, (height - 105) / 26);
            int selected = entries.indexOf(targetRegion.serverMessageKey);
            int first = page * perPage;
            if (selected >= first && selected < first + perPage) {
                int y = 44 + (selected - first) * 26;
                context.drawBorder(width / 2 - rowWidth / 2, y, rowWidth, 22, 0xFFFF3030);
            }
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
