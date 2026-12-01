package pl.kopia;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Wiadomosci zapisywane sa tylko wtedy, gdy przyszly w pakiecie od serwera. */
public final class ServerMessages {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("kopiaekranu_serwer.json");
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)?");
    private static final Map<String, SavedMessage> MESSAGES = new LinkedHashMap<>();

    /** ALL, RANGE lub NUMBER. */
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
                    // Wczytuj wyłącznie zapamiętane podtytuły serwera; odrzuć stare overlaye i tytuły.
                    if (!isSupportedSource(message.source)) continue;
                    MESSAGES.put(normalize(message.sample), message);
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[kopiaekranu] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    /** Wywolywane tylko z mixina pakietow serwera, nie z lokalnych wywolan HUD. */
    public static void receive(String source, Text text) {
        if (!isSupportedSource(source) || text == null) return;
        String plain = text.getString();
        if (plain == null || plain.isBlank()) return;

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

    public static List<String> keys() {
        return new ArrayList<>(MESSAGES.keySet());
    }

    public static String sample(String key) {
        SavedMessage message = MESSAGES.get(key);
        return message == null ? "" : message.sample;
    }

    public static String source(String key) {
        SavedMessage message = MESSAGES.get(key);
        return message == null ? "Serwer" : message.source;
    }

    /** Przy wierszu "nick 34.6 ❤" numery nicku nie sa liczone jako wartosci. */
    private static Matcher valueNumbers(String text) {
        Matcher matcher = NUMBER.matcher(text);
        int start = valueStart(text);
        matcher.region(start, text.length());
        return matcher;
    }

    private static int valueStart(String text) {
        if (text.indexOf('♥') >= 0 || text.indexOf('❤') >= 0) {
            int space = text.indexOf(' ');
            if (space > 0) return space + 1;
        }
        return 0;
    }

    public static int[] selectionRange(String key, String text) {
        SavedMessage message = MESSAGES.get(key);
        if (message == null || text == null) return null;

        if ("NUMBER".equals(message.selectionMode)) {
            Matcher matcher = valueNumbers(text);
            int index = 0;
            while (matcher.find()) {
                if (index++ == message.numberIndex) return new int[]{matcher.start(), matcher.end()};
            }
            return null;
        }
        if ("RANGE".equals(message.selectionMode)) {
            int start = Math.max(0, Math.min(message.selectionStart, text.length()));
            int end = Math.max(start, Math.min(message.selectionEnd, text.length()));
            return end > start ? new int[]{start, end} : null;
        }
        return new int[]{0, text.length()};
    }

    public static String selectedNumber(String key, String text) {
        SavedMessage message = MESSAGES.get(key);
        if (message == null || !"NUMBER".equals(message.selectionMode)) return null;

        Matcher matcher = valueNumbers(text);
        int index = 0;
        while (matcher.find()) {
            if (index++ == message.numberIndex) return matcher.group();
        }
        return null;
    }

    public static void saveSelection(String key, String sample, int start, int end) {
        SavedMessage message = MESSAGES.get(key);
        if (message == null || sample == null) return;

        int left = Math.max(0, Math.min(Math.min(start, end), sample.length()));
        int right = Math.max(left, Math.min(Math.max(start, end), sample.length()));
        if (right <= left) {
            clearSelection(key);
            return;
        }

        // Pelny token liczbowy zapisujemy jako numer w tekscie, nie jako indeks znakow.
        // W wierszu z sercem pomijamy tez cyfry nalezace do nicku gracza.
        Matcher matcher = valueNumbers(sample);
        int numberIndex = 0;
        while (matcher.find()) {
            if (left <= matcher.start() && right >= matcher.end()) {
                message.selectionMode = "NUMBER";
                message.numberIndex = numberIndex;
                message.selectionStart = matcher.start();
                message.selectionEnd = matcher.end();
                save();
                return;
            }
            numberIndex++;
        }

        message.selectionMode = "RANGE";
        message.selectionStart = left;
        message.selectionEnd = right;
        save();
    }

    public static void clearSelection(String key) {
        SavedMessage message = MESSAGES.get(key);
        if (message == null) return;
        message.selectionMode = "ALL";
        message.selectionStart = 0;
        message.selectionEnd = message.sample.length();
        save();
    }

    private static boolean isSupportedSource(String source) {
        return "Podtytuł".equals(source) || "Wiadomość na pasku akcji".equals(source);
    }

    private static String normalize(String text) {
        // Jeden wpis na szablon wiadomości: zmienne liczby (serca, odliczanie,
        // czas teleportacji) nie tworzą nowych pozycji na liście. Normalizujemy
        // również cyfry w nickach, aby zmiana wartości nigdy nie duplikowała wpisu.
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
