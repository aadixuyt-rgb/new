package pl.kopia;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Wiadomosci z paska akcji pochodzace z pakietow serwera. */
public final class ServerMessages {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("kopiaekranu_serwer.json");
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)?");
    // Akceptuj wyłącznie status gracza: nick, wartość liczbowa i symbol serca.
    private static final Pattern PLAYER_STATUS = Pattern.compile("^\\S+\\s+\\d+(?:[.,]\\d+)?\\s*[♥❤♡]\\uFE0F?$");
    private static final Map<String, SavedMessage> MESSAGES = new LinkedHashMap<>();

    /** Zachowuje zgodnosc ze starym plikiem konfiguracyjnym. */
    public static final class SavedMessage {
        public String source = "";
        public String sample = "";
        public String selectionMode = "ALL";
        public int selectionStart;
        public int selectionEnd;
        public int numberIndex;

        public SavedMessage() {}
    }

    private ServerMessages() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            SavedMessage[] saved = new Gson().fromJson(Files.readString(FILE), SavedMessage[].class);
            if (saved != null) {
                for (SavedMessage message : saved) {
                    if (message == null || message.sample == null || message.sample.isBlank()) continue;
                    // Odrzuc historyczne wpisy niezawierajace statusu nick + liczba + serce.
                    if (!isSupportedSource(message.source) || !isPlayerStatus(message.sample)) continue;
                    MESSAGES.put(normalize(message.sample), message);
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[kopiaekranu] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    /** Wywolywane tylko dla pakietow paska akcji. */
    public static void receive(String source, Text text) {
        if (!isSupportedSource(source) || text == null) return;
        String plain = text.getString();
        if (plain == null || plain.isBlank() || !isPlayerStatus(plain)) return;

        String key = normalize(plain);
        SavedMessage saved = MESSAGES.computeIfAbsent(key, ignored -> new SavedMessage());
        boolean changed = !plain.equals(saved.sample) || !source.equals(saved.source);
        saved.source = source;
        saved.sample = plain;
        if (changed) save();
    }

    public static String findKey(String text) {
        if (text == null || text.isBlank()) return null;
        String key = normalize(text);
        return MESSAGES.containsKey(key) ? key : null;
    }

    private static boolean isSupportedSource(String source) {
        return "Wiadomość na pasku akcji".equals(source);
    }

    private static boolean isPlayerStatus(String text) {
        if (text == null) return false;
        String compact = text.trim().replaceAll("\\s+", " ");
        return PLAYER_STATUS.matcher(compact).matches();
    }

    private static String normalize(String text) {
        String compact = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        return NUMBER.matcher(compact).replaceAll("#");
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, new Gson().toJson(MESSAGES.values()));
        } catch (IOException e) {
            System.err.println("[kopiaekranu] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
