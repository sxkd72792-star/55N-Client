package dev.n55.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.n55.client.N55Client;
import dev.n55.client.core.Module;

/** Serialises/deserialises the settings of one module. */
public final class SettingManager {
    private SettingManager() {}

    public static JsonObject write(Module module) {
        JsonObject o = new JsonObject();
        for (Setting<?> s : module.getSettings()) o.add(s.name, s.toJson());
        return o;
    }

    public static void read(Module module, JsonObject o) {
        for (Setting<?> s : module.getSettings()) {
            JsonElement el = o.get(s.name);
            if (el == null) continue;
            try {
                s.fromJson(el);
            } catch (RuntimeException ex) {
                N55Client.LOGGER.warn("Bad value for {}.{}, keeping default", module.getName(), s.name, ex);
            }
        }
    }

    public static void resetAll(Module module) {
        for (Setting<?> s : module.getSettings()) s.reset();
    }
}
