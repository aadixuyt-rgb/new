package pl.kopia;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Wiadomosci z serwera i wybor, ktore z nich pokazywac w okienku. */
public final class ServerMessages {
    /** Ostatnia wersja wiadomosci danego rodzaju */
    public record Message(String source, Text text, long time) {}

    private static final int LIMIT = 100;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kopiaekranu_serwer.json");
    private static final Set<String> SELECTED = new HashSet<>();

    /** Kolejnosc: najdawniej odebrane na poczatku */
    private static final Map<String, Message> SEEN = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Message> eldest) {
            return size() > LIMIT;
        }
    };

    private ServerMessages() {}

    public static void receive(String source, Text text) {
        if (text == null) return;
        String plain = Formatting.strip(text.getString()).trim();
        if (plain.isEmpty()) return;
        // Liczby zastepujemy #, zeby "Teleportacja za 3" i "za 2" byly jedna pozycja
        String key = source + "|" + plain.replaceAll("\\d+([.,:]\\d+)*", "#");
        SEEN.put(key, new Message(source, text, System.currentTimeMillis()));
    }

    /** Od ostatnio odebranych */
    public static List<Map.Entry<String, Message>> list() {
        List<Map.Entry<String, Message>> result = new ArrayList<>();
        for (Map.Entry<String, Message> e : SEEN.entrySet()) {
            result.add(0, Map.entry(e.getKey(), e.getValue()));
        }
        return result;
    }

    public static boolean isSelected(String key) {
        return SELECTED.contains(key);
    }

    public static void toggle(String key) {
        if (!SELECTED.remove(key)) {
            SELECTED.add(key);
            addWindow();
        }
        save();
    }

    public static void clearSelection() {
        SELECTED.clear();
        save();
    }

    /** Okienko na wiadomosci - mozna je przesuwac i powiekszac jak inne. */
    private static void addWindow() {
        if (Regions.LIST.stream().anyMatch(r -> r.server)) return;
        Region r = new Region();
        r.server = true;
        r.srcW = 0.4f;
        r.srcH = 0.1f;
        r.x = 0.3f;
        r.y = 0.4f;
        Regions.LIST.add(r);
        Regions.save();
    }

    public static void draw(DrawContext context, Region r) {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();

        List<Text> lines = new ArrayList<>();
        for (Map.Entry<String, Message> e : SEEN.entrySet()) {
            // Wiadomosc znika 3 sekundy po ostatnim odebraniu
            if (SELECTED.contains(e.getKey()) && now - e.getValue().time() < 3000) {
                lines.add(e.getValue().text());
            }
        }
        if (lines.isEmpty() && client.currentScreen instanceof KopiaScreen) {
            lines.add(Text.literal("(wiadomości z serwera)"));
        }

        context.getMatrices().push();
        context.getMatrices().translate(
                r.x * context.getScaledWindowWidth(), r.y * context.getScaledWindowHeight(), 0f);
        context.getMatrices().scale(r.scale, r.scale, 1f);
        for (int i = 0; i < lines.size(); i++) {
            context.drawText(client.textRenderer, lines.get(i), 2, 2 + i * 10, 0xFFFFFFFF, true);
        }
        context.getMatrices().pop();
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            String[] saved = new Gson().fromJson(Files.readString(FILE), String[].class);
            if (saved != null) SELECTED.addAll(Arrays.asList(saved));
        } catch (IOException | RuntimeException e) {
            System.err.println("[kopiaekranu] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(SELECTED));
        } catch (IOException e) {
            System.err.println("[kopiaekranu] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
