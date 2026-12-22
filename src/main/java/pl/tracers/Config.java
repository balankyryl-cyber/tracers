package pl.tracers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tracers.json");

    public boolean enabled = true;
    public boolean skeleton = true;
    public boolean tracers = true;
    public boolean panel = true;
    public boolean armor = true;
    public boolean durability = true;
    public boolean hands = true;
    public boolean hearts = true;
    public boolean distance = true;
    public boolean compass = true;
    public float compassScale = 1.0f;

    public float scale = 1.0f;
    public float height = 0.5f;
    public float lineWidth = 1.0f;
    public int range = 64;
    public int bgAlpha = 150;

    public int skeletonColor = 0xFFFFFF;
    public int tracerColor = 0xFF3030;
    public int bgColor = 0x101010;
    public int textColor = 0xFFFFFF;

    public static Config load() {
        if (Files.exists(FILE)) {
            try {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            } catch (IOException | RuntimeException e) {
                System.err.println("[Tracers] Nie udalo sie wczytac configu: " + e);
            }
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Tracers] Nie udalo sie zapisac configu: " + e);
        }
    }
}
