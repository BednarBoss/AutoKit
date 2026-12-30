package pl.autokit;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public boolean enabled = false;
    public String command = "kit";
    public String kitIcon = "minecraft:chainmail_chestplate";
    public int intervalSeconds = 120;
    public int delayTicks = 10;
    public int slot = 13;
    public Set<String> items = new LinkedHashSet<>(List.of("minecraft:ender_pearl"));
    public int scale = 100;
    public int accent = 0;
    public int background = 0;

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("autokit.json"); }

    public static Config load() {
        try {
            Config c = new GsonBuilder().create().fromJson(Files.readString(path()), Config.class);
            if (c != null) return c;
        } catch (Exception ignored) { }
        return new Config();
    }

    public void save() {
        try { Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
