package dev.n55.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.n55.client.N55Client;
import dev.n55.client.core.Module;
import dev.n55.client.core.ModuleManager;
import dev.n55.client.setting.SettingManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/** JSON config with named profiles: .minecraft/config/n55client/profiles/NAME.json */
public final class ConfigManager {
    public static final String DEFAULT_PROFILE = "default";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ModuleManager modules;
    private final Path root = FabricLoader.getInstance().getConfigDir().resolve("n55client");
    private final Path profilesDir = root.resolve("profiles");
    private final Path activeFile = root.resolve("active.txt");
    private String active = DEFAULT_PROFILE;

    public ConfigManager(ModuleManager modules) { this.modules = modules; }

    public String getActive() { return active; }

    public void init() {
        try {
            Files.createDirectories(profilesDir);
            if (Files.exists(activeFile)) {
                String s = sanitize(Files.readString(activeFile, StandardCharsets.UTF_8).trim());
                if (!s.isEmpty()) active = s;
            }
        } catch (IOException e) {
            N55Client.LOGGER.error("Could not prepare config directory", e);
        }
        if (!loadProfile(active)) saveProfile(active);
    }

    public void save() { saveProfile(active); }

    public synchronized void saveProfile(String name) {
        JsonObject out = new JsonObject();
        out.addProperty("client", N55Client.NAME);
        JsonObject mods = new JsonObject();
        for (Module m : modules.all()) {
            JsonObject o = new JsonObject();
            if (m.persistsEnabled()) o.addProperty("enabled", m.isEnabled());
            o.addProperty("key", m.getKey());
            o.add("settings", SettingManager.write(m));
            mods.add(m.getName(), o);
        }
        out.add("modules", mods);
        try {
            Files.createDirectories(profilesDir);
            Files.writeString(profileFile(name), GSON.toJson(out), StandardCharsets.UTF_8);
        } catch (IOException e) {
            N55Client.LOGGER.error("Could not save profile '{}'", name, e);
        }
    }

    public synchronized boolean loadProfile(String name) {
        Path file = profileFile(name);
        if (!Files.isRegularFile(file)) return false;
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) return false;
            JsonObject mods = parsed.getAsJsonObject().has("modules") && parsed.getAsJsonObject().get("modules").isJsonObject()
                    ? parsed.getAsJsonObject().getAsJsonObject("modules") : new JsonObject();
            for (Module m : modules.all()) {
                JsonElement el = mods.get(m.getName());
                if (el == null || !el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                if (o.has("key") && o.get("key").isJsonPrimitive()) m.setKey(o.get("key").getAsInt());
                if (o.has("settings") && o.get("settings").isJsonObject()) SettingManager.read(m, o.getAsJsonObject("settings"));
                if (m.persistsEnabled() && o.has("enabled") && o.get("enabled").isJsonPrimitive()) {
                    m.setEnabled(o.get("enabled").getAsBoolean());
                }
            }
            return true;
        } catch (IOException | RuntimeException e) {
            N55Client.LOGGER.error("Could not load profile '{}'", name, e);
            return false;
        }
    }

    public List<String> listProfiles() {
        List<String> names = new ArrayList<>();
        try (Stream<Path> s = Files.list(profilesDir)) {
            s.map(p -> p.getFileName().toString())
                    .filter(f -> f.endsWith(".json"))
                    .map(f -> f.substring(0, f.length() - 5))
                    .forEach(names::add);
        } catch (IOException e) {
            N55Client.LOGGER.error("Could not list profiles", e);
        }
        if (!names.contains(active)) names.add(active);
        Collections.sort(names);
        return names;
    }

    public void switchProfile(String name) {
        name = sanitize(name);
        if (name.isEmpty() || name.equals(active)) return;
        saveProfile(active);
        active = name;
        writeActive();
        if (!loadProfile(active)) saveProfile(active);
    }

    /** Creates a profile from the current state and makes it active. */
    public void createProfile(String name) {
        name = sanitize(name);
        if (name.isEmpty()) return;
        saveProfile(active);
        active = name;
        writeActive();
        saveProfile(active);
    }

    public void deleteActiveProfile() {
        if (active.equals(DEFAULT_PROFILE)) return;
        try {
            Files.deleteIfExists(profileFile(active));
        } catch (IOException e) {
            N55Client.LOGGER.error("Could not delete profile '{}'", active, e);
        }
        active = DEFAULT_PROFILE;
        writeActive();
        if (!loadProfile(active)) saveProfile(active);
    }

    private void writeActive() {
        try {
            Files.createDirectories(root);
            Files.writeString(activeFile, active, StandardCharsets.UTF_8);
        } catch (IOException e) {
            N55Client.LOGGER.error("Could not write active profile", e);
        }
    }

    private Path profileFile(String name) { return profilesDir.resolve(sanitize(name) + ".json"); }

    public static String sanitize(String name) {
        String s = name == null ? "" : name.replaceAll("[^A-Za-z0-9_-]", "");
        return s.length() > 24 ? s.substring(0, 24) : s;
    }
}
