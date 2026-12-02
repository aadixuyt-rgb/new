package pl.kopia;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ustawienia interfejsu kopiowania ekranu. */
public final class KopiaConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("kopiaekranu-settings.json");

    public static boolean moveNumberAbove = true;

    private KopiaConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject json = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (json.has("moveNumberAbove")) {
                moveNumberAbove = json.get("moveNumberAbove").getAsBoolean();
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[kopiaekranu] Nie mozna wczytac ustawien " + FILE + ": " + e);
        }
    }

    public static void save() {
        try {
            JsonObject json = new JsonObject();
            json.addProperty("moveNumberAbove", moveNumberAbove);
            Files.writeString(FILE, json.toString());
        } catch (IOException e) {
            System.err.println("[kopiaekranu] Nie mozna zapisac ustawien " + FILE + ": " + e);
        }
    }
}
