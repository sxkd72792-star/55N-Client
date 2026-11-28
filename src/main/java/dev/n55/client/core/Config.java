package dev.n55.client.core;

import dev.n55.client.N55Client;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private static boolean loading;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("n55client.properties");
    }

    /** @return true if a config file existed. */
    public static boolean load(ModuleManager mm) {
        Path f = file();
        if (!Files.exists(f)) return false;
        loading = true;
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            for (Module m : mm.all()) {
                for (Setting<?> s : m.getSettings()) {
                    String v = p.getProperty("s." + m.name + "." + s.name);
                    if (v != null) s.load(v);
                }
                String e = p.getProperty("m." + m.name);
                String kk = p.getProperty("k." + m.name);
                if (kk != null) {
                    try {
                        m.key = Integer.parseInt(kk);
                    } catch (NumberFormatException ignored) {
                    }
                }
                if (e != null && m.toggleable()) m.setEnabled(Boolean.parseBoolean(e));
            }
        } catch (Exception ex) {
            N55Client.LOGGER.error("Could not load config", ex);
        } finally {
            loading = false;
        }
        return true;
    }

    public static void save() {
        if (loading || N55Client.MODULES == null) return;
        Properties p = new Properties();
        for (Module m : N55Client.MODULES.all()) {
            if (m.toggleable()) {
                p.setProperty("m." + m.name, Boolean.toString(m.isEnabled()));
                p.setProperty("k." + m.name, Integer.toString(m.key));
            }
            for (Setting<?> s : m.getSettings()) p.setProperty("s." + m.name + "." + s.name, s.save());
        }
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "55N Client");
        } catch (Exception ex) {
            N55Client.LOGGER.error("Could not save config", ex);
        }
    }
}
