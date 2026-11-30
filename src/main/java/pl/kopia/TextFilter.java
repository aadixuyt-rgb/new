package pl.kopia;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lista wykrytych napisow oraz wybor, ktore maja byc widoczne w kopii. */
public final class TextFilter {
    /** Wybor uzytkownika, zapisywany w config/kopiaekranu_napisy.json */
    public static class Settings {
        public boolean defaultVisible = true;
        public boolean showHearts = false;
        public Map<String, Boolean> choices = new HashMap<>();
    }

    /** Wykryty napis: skad pochodzi i jak ostatnio wygladal */
    public static class Seen {
        public String source;
        public String sample;
    }

    private static final int LIMIT = 200;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kopiaekranu_napisy.json");
    public static Settings settings = new Settings();

    /** Kolejnosc: najdawniej widziane na poczatku */
    private static final Map<String, Seen> SEEN = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Seen> eldest) {
            return size() > LIMIT;
        }
    };

    private TextFilter() {}

    /** Zapisuje napis na liscie i zwraca jego klucz. Liczby zastepujemy #, zeby odliczanie bylo jedna pozycja. */
    static String register(String text) {
        String pattern = text.replaceAll("\\d+([.,:]\\d+)*", "#").trim();
        Seen seen = SEEN.get(pattern);
        if (seen == null) {
            seen = new Seen();
            seen.source = findSource();
            SEEN.put(pattern, seen);
        }
        seen.sample = text.trim();
        return pattern;
    }

    /** Pierwsza klasa na stosie spoza gry i Fabrica nalezy do moda, ktory rysuje napis. */
    private static String findSource() {
        String className = StackWalker.getInstance().walk(frames -> frames
                .map(StackWalker.StackFrame::getClassName)
                .filter(name -> !(name.startsWith("net.minecraft.") || name.startsWith("com.mojang.")
                        || name.startsWith("net.fabricmc.") || name.startsWith("org.spongepowered.")
                        || name.startsWith("java.") || name.startsWith("jdk.")
                        || name.startsWith("pl.kopia.")))
                .findFirst()
                .orElse(null));
        if (className == null) return "Gra/serwer";

        String file = className.replace('.', '/') + ".class";
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (mod.findPath(file).isPresent()) return mod.getMetadata().getName();
        }
        return "Inne";
    }

    /** Od ostatnio widzianych */
    public static List<Map.Entry<String, Seen>> list() {
        List<Map.Entry<String, Seen>> result = new ArrayList<>();
        for (Map.Entry<String, Seen> e : SEEN.entrySet()) {
            result.add(0, Map.entry(e.getKey(), e.getValue()));
        }
        return result;
    }

    public static boolean isVisible(String key) {
        return settings.choices.getOrDefault(key, settings.defaultVisible);
    }

    public static void toggle(String key) {
        settings.choices.put(key, !isVisible(key));
        save();
    }

    public static void setAll(boolean visible) {
        settings.defaultVisible = visible;
        settings.choices.clear();
        save();
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Settings saved = new Gson().fromJson(Files.readString(FILE), Settings.class);
            if (saved != null && saved.choices != null) settings = saved;
        } catch (IOException | RuntimeException e) {
            System.err.println("[kopiaekranu] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(settings));
        } catch (IOException e) {
            System.err.println("[kopiaekranu] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
