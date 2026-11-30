package pl.kopia;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Lista kopii, zapisywana w config/kopiaekranu.json. */
public final class Regions {
    public static final List<Region> LIST = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kopiaekranu.json");

    private Regions() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Region[] saved = new Gson().fromJson(Files.readString(FILE), Region[].class);
            if (saved != null) LIST.addAll(Arrays.asList(saved));
        } catch (IOException | RuntimeException e) {
            System.err.println("[kopiaekranu] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(LIST));
        } catch (IOException e) {
            System.err.println("[kopiaekranu] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
